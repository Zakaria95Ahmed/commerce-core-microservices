package com.ecommerce.catalog.api;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

public interface CatalogOrderFacade {

    record CatalogProductSnapshot(
            UUID productId,
            String sku,
            String slug,
            String nameAr,
            String nameEn,
            String primaryImageUrl,
            BigDecimal effectivePrice,
            String currencyCode,
            int availableStock
    ) {
    }

    /**
     * Validates stock and atomically reserves/deducts requested quantities for checkout.
     * Throws 409 OUT_OF_STOCK if any product lacks sufficient stock.
     */
    Map<UUID, CatalogProductSnapshot> reserveStockForOrder(Map<UUID, Integer> requestedQuantities);

    /**
     * Releases previously deducted stock when an order is cancelled.
     */
    void releaseStockForOrder(Map<UUID, Integer> quantitiesToRestore);
}