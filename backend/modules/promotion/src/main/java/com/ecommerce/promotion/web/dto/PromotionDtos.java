package com.ecommerce.promotion.web.dto;

import com.ecommerce.promotion.domain.model.DiscountType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class PromotionDtos {

    private PromotionDtos() {
    }

    public record SaveCouponRequest(
            @NotBlank @Size(max = 50) String code,
            @NotBlank @Size(max = 160) String titleAr,
            @Size(max = 160) String titleEn,
            @NotNull DiscountType discountType,
            @NotNull @DecimalMin("0.01") BigDecimal discountValue,
            @NotBlank @Size(min = 3, max = 3) String currencyCode,
            @DecimalMin("0.00") BigDecimal minOrderAmount,
            @DecimalMin("0.01") BigDecimal maxDiscountAmount,
            Integer usageLimit,
            Instant startsAt,
            Instant endsAt,
            boolean active
    ) {
    }

    public record ValidateCouponRequest(
            @NotBlank @Size(max = 50) String code,
            @NotNull @DecimalMin("0.01") BigDecimal subtotalAmount,
            @NotBlank @Size(min = 3, max = 3) String currencyCode
    ) {
    }

    public record CouponResponse(
            UUID id,
            String code,
            String title,
            String titleAr,
            String titleEn,
            DiscountType discountType,
            BigDecimal discountValue,
            String currencyCode,
            BigDecimal minOrderAmount,
            BigDecimal maxDiscountAmount,
            Integer usageLimit,
            int usedCount,
            Instant startsAt,
            Instant endsAt,
            boolean active,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record ValidateCouponResponse(
            boolean valid,
            String code,
            String title,
            DiscountType discountType,
            BigDecimal discountValue,
            BigDecimal discountAmount,
            BigDecimal finalSubtotal,
            String currencyCode,
            String reasonCode
    ) {
    }
}