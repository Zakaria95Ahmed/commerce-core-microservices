package com.ecommerce.inventory.api;

import java.util.UUID;

public interface InventoryStockPort {

    record ProductStockSnapshot(
            UUID productId,
            String sku,
            String nameAr,
            String nameEn,
            int balanceAfter
    ) {
    }

    ProductStockSnapshot adjustProductStock(UUID productId, int quantityDelta);
}