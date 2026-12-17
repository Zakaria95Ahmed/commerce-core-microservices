package com.ecommerce.catalog.application;

import com.ecommerce.catalog.api.CatalogInventoryFacade;
import com.ecommerce.catalog.domain.entity.Product;
import com.ecommerce.catalog.domain.entity.ProductTranslation;
import com.ecommerce.catalog.infrastructure.persistence.ProductRepository;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class CatalogInventoryFacadeImpl implements CatalogInventoryFacade {

    private final ProductRepository productRepository;

    public CatalogInventoryFacadeImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    @Transactional
    public StockAdjustmentResult adjustStock(UUID productId, int quantityDelta) {
        if (quantityDelta == 0) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Stock delta must not be zero");
        }
        Product product = productRepository.findWithDetailsById(productId)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Product not found"));

        int nextBalance = product.getStockQuantity() + quantityDelta;
        if (nextBalance < 0) {
            throw new DomainException(
                    HttpStatus.CONFLICT,
                    "INSUFFICIENT_STOCK",
                    "Stock adjustment would result in a negative balance",
                    Map.of("sku", product.getSku(), "currentStock", product.getStockQuantity(), "requestedDelta", quantityDelta)
            );
        }

        product.updateStockQuantity(nextBalance, Instant.now());
        productRepository.save(product);

        String nameAr = product.resolveTranslation("ar").getName();
        String nameEn = product.getTranslations().stream()
                .filter(t -> "en".equalsIgnoreCase(t.getLocale()))
                .map(ProductTranslation::getName)
                .findFirst()
                .orElse(null);

        return new StockAdjustmentResult(product.getId(), product.getSku(), nameAr, nameEn, nextBalance);
    }
}