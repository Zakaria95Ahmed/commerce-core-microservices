package com.ecommerce.settings.api;

import java.math.BigDecimal;

public interface StoreSettingsQueryFacade {

    record StorePricingRules(
            BigDecimal freeShippingThreshold,
            BigDecimal flatShippingFee,
            BigDecimal vatRatePercent
    ) {
    }

    StorePricingRules getPricingRules();
}