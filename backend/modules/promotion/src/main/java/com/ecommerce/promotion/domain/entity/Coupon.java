package com.ecommerce.promotion.domain.entity;

import com.ecommerce.promotion.domain.model.DiscountType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "coupon", schema = "promotion")
public class Coupon {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    @Column(name = "title_ar", nullable = false, length = 160)
    private String titleAr;

    @Column(name = "title_en", length = 160)
    private String titleEn;

    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false, length = 20)
    private DiscountType discountType;

    @Column(name = "discount_value", nullable = false, precision = 19, scale = 4)
    private BigDecimal discountValue;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode;

    @Column(name = "min_order_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal minOrderAmount;

    @Column(name = "max_discount_amount", precision = 19, scale = 4)
    private BigDecimal maxDiscountAmount;

    @Column(name = "usage_limit")
    private Integer usageLimit;

    @Column(name = "used_count", nullable = false)
    private int usedCount;

    @Column(name = "starts_at")
    private Instant startsAt;

    @Column(name = "ends_at")
    private Instant endsAt;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Coupon() {
        // Required by JPA
    }

    private Coupon(
            UUID id,
            String code,
            String titleAr,
            String titleEn,
            DiscountType discountType,
            BigDecimal discountValue,
            String currencyCode,
            BigDecimal minOrderAmount,
            BigDecimal maxDiscountAmount,
            Integer usageLimit,
            Instant startsAt,
            Instant endsAt,
            Instant now
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.code = requireNonBlank(code, "code").toUpperCase(Locale.ROOT);
        this.usedCount = 0;
        this.active = true;
        this.createdAt = Objects.requireNonNull(now, "createdAt is required");
        updateDetails(titleAr, titleEn, discountType, discountValue, currencyCode, minOrderAmount, maxDiscountAmount, usageLimit, startsAt, endsAt, true, now);
    }

    public static Coupon create(
            String code,
            String titleAr,
            String titleEn,
            DiscountType discountType,
            BigDecimal discountValue,
            String currencyCode,
            BigDecimal minOrderAmount,
            BigDecimal maxDiscountAmount,
            Integer usageLimit,
            Instant startsAt,
            Instant endsAt,
            Instant now
    ) {
        return new Coupon(
                UUID.randomUUID(), code, titleAr, titleEn, discountType, discountValue,
                currencyCode, minOrderAmount, maxDiscountAmount, usageLimit, startsAt, endsAt, now
        );
    }

    public void updateDetails(
            String titleAr,
            String titleEn,
            DiscountType discountType,
            BigDecimal discountValue,
            String currencyCode,
            BigDecimal minOrderAmount,
            BigDecimal maxDiscountAmount,
            Integer usageLimit,
            Instant startsAt,
            Instant endsAt,
            boolean active,
            Instant now
    ) {
        this.titleAr = requireNonBlank(titleAr, "titleAr");
        this.titleEn = (titleEn == null || titleEn.isBlank()) ? null : titleEn.trim();
        this.discountType = Objects.requireNonNull(discountType, "discountType is required");
        Objects.requireNonNull(discountValue, "discountValue is required");
        if (discountValue.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Discount value must be greater than zero");
        }
        if (discountType == DiscountType.PERCENTAGE && discountValue.compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException("Percentage discount cannot exceed 100");
        }
        this.discountValue = discountValue.setScale(4, RoundingMode.HALF_UP);
        this.currencyCode = requireNonBlank(currencyCode, "currencyCode").toUpperCase(Locale.ROOT);
        BigDecimal minAmt = minOrderAmount == null ? BigDecimal.ZERO : minOrderAmount;
        if (minAmt.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Minimum order amount cannot be negative");
        }
        this.minOrderAmount = minAmt.setScale(4, RoundingMode.HALF_UP);
        if (maxDiscountAmount != null && maxDiscountAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Max discount amount must be positive");
        }
        this.maxDiscountAmount = maxDiscountAmount == null ? null : maxDiscountAmount.setScale(4, RoundingMode.HALF_UP);
        if (usageLimit != null && usageLimit <= 0) {
            throw new IllegalArgumentException("Usage limit must be positive");
        }
        this.usageLimit = usageLimit;
        if (startsAt != null && endsAt != null && !endsAt.isAfter(startsAt)) {
            throw new IllegalArgumentException("Coupon end time must be after start time");
        }
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.active = active;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public boolean isValidAt(Instant now) {
        if (!active) return false;
        if (startsAt != null && now.isBefore(startsAt)) return false;
        if (endsAt != null && now.isAfter(endsAt)) return false;
        return usageLimit == null || usedCount < usageLimit;
    }

    public void recordRedemption(Instant now) {
        if (!isValidAt(now)) {
            throw new IllegalStateException("Coupon cannot be redeemed: inactive, expired, or usage limit reached");
        }
        this.usedCount++;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public BigDecimal calculateDiscount(BigDecimal orderSubtotal) {
        Objects.requireNonNull(orderSubtotal, "orderSubtotal is required");
        if (orderSubtotal.compareTo(minOrderAmount) < 0) {
            return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        }
        BigDecimal rawDiscount;
        if (discountType == DiscountType.PERCENTAGE) {
            rawDiscount = orderSubtotal.multiply(discountValue).divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
            if (maxDiscountAmount != null && rawDiscount.compareTo(maxDiscountAmount) > 0) {
                rawDiscount = maxDiscountAmount;
            }
        } else {
            rawDiscount = discountValue;
        }
        if (rawDiscount.compareTo(orderSubtotal) > 0) {
            rawDiscount = orderSubtotal;
        }
        return rawDiscount.setScale(4, RoundingMode.HALF_UP);
    }

    public String resolveTitle(String locale) {
        if ("en".equalsIgnoreCase(locale) && titleEn != null && !titleEn.isBlank()) {
            return titleEn;
        }
        return titleAr;
    }

    public UUID getId() { return id; }
    public String getCode() { return code; }
    public String getTitleAr() { return titleAr; }
    public String getTitleEn() { return titleEn; }
    public DiscountType getDiscountType() { return discountType; }
    public BigDecimal getDiscountValue() { return discountValue; }
    public String getCurrencyCode() { return currencyCode; }
    public BigDecimal getMinOrderAmount() { return minOrderAmount; }
    public BigDecimal getMaxDiscountAmount() { return maxDiscountAmount; }
    public Integer getUsageLimit() { return usageLimit; }
    public int getUsedCount() { return usedCount; }
    public Instant getStartsAt() { return startsAt; }
    public Instant getEndsAt() { return endsAt; }
    public boolean isActive() { return active; }
    public long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}