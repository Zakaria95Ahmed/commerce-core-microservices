package com.ecommerce.catalog.api;

import java.util.UUID;

public interface ProductPurchaseVerificationPort {

    boolean hasVerifiedPurchase(UUID userId, UUID productId);
}