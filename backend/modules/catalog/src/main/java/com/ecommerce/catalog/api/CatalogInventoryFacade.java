package com.ecommerce.catalog.api;

import java.util.UUID;

public interface CatalogInventoryFacade {

    record StockAdjustmentResult(
            UUID productId,
            String sku,
            String nameAr,
            String nameEn,
            int balanceAfter
    ) {
    }

    StockAdjustmentResult adjustStock(UUID productId, int quantityDelta);
}