package com.ecommerce.currency.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;

public final class CurrencyDtos {

    private CurrencyDtos() {
    }

    public record CurrencyRateResponse(
            String code,
            String name,
            String nameAr,
            String nameEn,
            String symbol,
            String symbolAr,
            String symbolEn,
            int decimalPlaces,
            BigDecimal rateFromBase,
            boolean baseCurrency,
            boolean active,
            Instant updatedAt
    ) {
    }

    public record UpdateCurrencyRateRequest(
            @NotNull @DecimalMin("0.000001") BigDecimal rateFromBase,
            boolean active
    ) {
    }
}