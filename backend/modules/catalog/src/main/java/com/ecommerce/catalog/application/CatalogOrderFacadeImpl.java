package com.ecommerce.catalog.application;

import com.ecommerce.catalog.api.CatalogOrderFacade;
import com.ecommerce.catalog.domain.entity.Product;
import com.ecommerce.catalog.domain.entity.ProductTranslation;
import com.ecommerce.catalog.infrastructure.persistence.ProductRepository;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CatalogOrderFacadeImpl implements CatalogOrderFacade {

    private final ProductRepository productRepository;

    public CatalogOrderFacadeImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    @Transactional
    public Map<UUID, CatalogProductSnapshot> reserveStockForOrder(Map<UUID, Integer> requestedQuantities) {
        if (requestedQuantities == null || requestedQuantities.isEmpty()) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Order must contain at least one item");
        }

        List<Product> products = productRepository.findAllWithDetailsByIdIn(requestedQuantities.keySet());
        Map<UUID, Product> productMap = products.stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        Instant now = Instant.now();
        Map<UUID, CatalogProductSnapshot> snapshots = new LinkedHashMap<>();

        for (Map.Entry<UUID, Integer> entry : requestedQuantities.entrySet()) {
            UUID productId = entry.getKey();
            int qty = entry.getValue() == null ? 0 : entry.getValue();
            if (qty <= 0) {
                throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Quantity must be positive");
            }

            Product product = productMap.get(productId);
            if (product == null || product.isDeleted() || !product.isActive()) {
                throw new DomainException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Product is no longer available");
            }

            if (product.getStockQuantity() < qty) {
                throw new DomainException(
                        HttpStatus.CONFLICT,
                        "OUT_OF_STOCK",
                        "Insufficient stock for product " + product.getSku(),
                        Map.of(
                                "productId", productId,
                                "sku", product.getSku(),
                                "available", product.getStockQuantity(),
                                "requested", qty
                        )
                );
            }

            product.updateStockQuantity(product.getStockQuantity() - qty, now);
            productRepository.save(product);

            String nameAr = product.resolveTranslation("ar").getName();
            String nameEn = product.getTranslations().stream()
                    .filter(t -> "en".equalsIgnoreCase(t.getLocale()))
                    .map(ProductTranslation::getName)
                    .findFirst()
                    .orElse(null);

            snapshots.put(productId, new CatalogProductSnapshot(
                    product.getId(),
                    product.getSku(),
                    product.getSlug(),
                    nameAr,
                    nameEn,
                    product.getPrimaryImageUrl(),
                    product.effectivePriceMoney().amount(),
                    product.getCurrencyCode(),
                    product.getStockQuantity()
            ));
        }

        return snapshots;
    }

    @Override
    @Transactional
    public void releaseStockForOrder(Map<UUID, Integer> quantitiesToRestore) {
        if (quantitiesToRestore == null || quantitiesToRestore.isEmpty()) {
            return;
        }
        List<Product> products = productRepository.findAllWithDetailsByIdIn(quantitiesToRestore.keySet());
        Instant now = Instant.now();
        for (Product product : products) {
            Integer qty = quantitiesToRestore.get(product.getId());
            if (qty != null && qty > 0 && !product.isDeleted()) {
                product.updateStockQuantity(product.getStockQuantity() + qty, now);
                productRepository.save(product);
            }
        }
    }
}