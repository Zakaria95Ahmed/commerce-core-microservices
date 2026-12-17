package com.ecommerce.promotion.api;

import java.math.BigDecimal;

public interface PromotionOrderFacade {

    record RedeemedCoupon(String code, BigDecimal discountAmount) {
    }

    RedeemedCoupon redeemCoupon(String code, BigDecimal orderSubtotal, String currencyCode);
}