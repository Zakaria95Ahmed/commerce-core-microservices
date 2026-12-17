package com.ecommerce.customer.api;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;

public interface WishlistProductPort {

    record WishlistProductSnapshot(
            UUID productId,
            String sku,
            String slug,
            String nameAr,
            String nameEn,
            BigDecimal originalPrice,
            BigDecimal promoPrice,
            BigDecimal effectivePrice,
            String currencyCode,
            boolean onPromo,
            boolean inStock,
            int stockQuantity,
            String primaryImageUrl
    ) {
    }

    Map<UUID, WishlistProductSnapshot> findActiveProductsByIds(Collection<UUID> productIds);

    boolean existsActiveProduct(UUID productId);
}