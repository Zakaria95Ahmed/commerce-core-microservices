package com.ecommerce.inventory.application;

import com.ecommerce.inventory.api.InventoryRecordingFacade;
import com.ecommerce.inventory.api.InventoryStockPort;
import com.ecommerce.inventory.domain.entity.StockMovement;
import com.ecommerce.inventory.domain.model.StockMovementType;
import com.ecommerce.inventory.infrastructure.persistence.StockMovementRepository;
import com.ecommerce.inventory.web.dto.InventoryDtos.RecordStockMovementRequest;
import com.ecommerce.inventory.web.dto.InventoryDtos.StockMovementPageResponse;
import com.ecommerce.inventory.web.dto.InventoryDtos.StockMovementResponse;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class InventoryService implements InventoryRecordingFacade {

    private final StockMovementRepository repository;
    private final InventoryStockPort stockPort;

    public InventoryService(StockMovementRepository repository, InventoryStockPort stockPort) {
        this.repository = repository;
        this.stockPort = stockPort;
    }

    public StockMovementPageResponse listMovements(String q, StockMovementType type, int page, int size, String acceptLanguage) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String cleanQ = (q == null || q.isBlank()) ? "" : q.trim().toLowerCase(Locale.ROOT);
        String locale = normalizeLocale(acceptLanguage);

        Page<StockMovement> result = repository.searchMovements(cleanQ, type, PageRequest.of(safePage, safeSize));
        var items = result.getContent().stream().map(m -> toResponse(m, locale)).toList();
        return new StockMovementPageResponse(items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public StockMovementResponse recordMovement(RecordStockMovementRequest req, String acceptLanguage) {
        int delta = resolveSignedDelta(req.movementType(), req.quantity());
        var snap = stockPort.adjustProductStock(req.productId(), delta);
        String actor = AuthenticatedUser.current().map(AuthenticatedUser::username).orElse("admin");

        StockMovement movement = StockMovement.create(
                snap.productId(),
                snap.sku(),
                snap.nameAr(),
                snap.nameEn(),
                req.movementType(),
                delta,
                snap.balanceAfter(),
                req.referenceCode(),
                req.note(),
                actor,
                Instant.now()
        );
        return toResponse(repository.save(movement), normalizeLocale(acceptLanguage));
    }

    @Override
    @Transactional
    public void recordPurchaseOrderReceipt(UUID productId, int quantity, String poNumber, String actor) {
        if (quantity <= 0) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Received quantity must be positive");
        }
        var snap = stockPort.adjustProductStock(productId, quantity);
        StockMovement movement = StockMovement.create(
                snap.productId(),
                snap.sku(),
                snap.nameAr(),
                snap.nameEn(),
                StockMovementType.PURCHASE_ORDER,
                quantity,
                snap.balanceAfter(),
                poNumber,
                "Auto-stocked from Purchase Order " + poNumber,
                actor,
                Instant.now()
        );
        repository.save(movement);
    }

    private static int resolveSignedDelta(StockMovementType type, int qty) {
        if (qty == 0) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Quantity must not be zero");
        }
        return switch (type) {
            case STOCK_IN, PURCHASE_ORDER -> Math.abs(qty);
            case STOCK_OUT -> -Math.abs(qty);
            case ADJUSTMENT -> qty;
        };
    }

    private static StockMovementResponse toResponse(StockMovement m, String locale) {
        return new StockMovementResponse(
                m.getId(),
                m.getProductId(),
                m.getSku(),
                m.resolveProductName(locale),
                m.getMovementType(),
                m.getQuantityDelta(),
                m.getBalanceAfter(),
                m.getReferenceCode(),
                m.getNote(),
                m.getCreatedBy(),
                m.getCreatedAt()
        );
    }

    private static String normalizeLocale(String acceptLanguage) {
        if (acceptLanguage == null || acceptLanguage.isBlank()) {
            return "ar";
        }
        return acceptLanguage.split(",")[0].trim().toLowerCase(Locale.ROOT).startsWith("en") ? "en" : "ar";
    }
}