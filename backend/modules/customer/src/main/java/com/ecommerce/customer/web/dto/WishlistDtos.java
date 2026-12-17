package com.ecommerce.customer.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class WishlistDtos {

    private WishlistDtos() {
    }

    public record SyncWishlistRequest(List<UUID> productIds) {
    }

    public record WishlistItemResponse(
            UUID id,
            UUID productId,
            String sku,
            String slug,
            String name,
            BigDecimal originalPrice,
            BigDecimal promoPrice,
            BigDecimal effectivePrice,
            String currencyCode,
            boolean onPromo,
            boolean inStock,
            int stockQuantity,
            String primaryImageUrl,
            Instant addedAt
    ) {
    }
}