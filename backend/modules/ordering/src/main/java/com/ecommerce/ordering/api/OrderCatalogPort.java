package com.ecommerce.ordering.api;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

public interface OrderCatalogPort {

    record OrderableProductSnapshot(
            UUID productId,
            String sku,
            String slug,
            String nameAr,
            String nameEn,
            String primaryImageUrl,
            BigDecimal effectivePrice,
            String currencyCode
    ) {
    }

    Map<UUID, OrderableProductSnapshot> reserveStock(Map<UUID, Integer> requestedQuantities);

    void releaseStock(Map<UUID, Integer> quantitiesToRestore);
}