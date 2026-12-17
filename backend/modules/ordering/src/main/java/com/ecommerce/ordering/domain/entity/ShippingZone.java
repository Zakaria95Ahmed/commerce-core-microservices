package com.ecommerce.ordering.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "shipping_zone", schema = "ordering")
public class ShippingZone {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "code", nullable = false, unique = true, length = 40)
    private String code;

    @Column(name = "name_ar", nullable = false, length = 120)
    private String nameAr;

    @Column(name = "name_en", length = 120)
    private String nameEn;

    @Column(name = "cities_csv", nullable = false, columnDefinition = "TEXT")
    private String citiesCsv;

    @Column(name = "shipping_fee", nullable = false, precision = 19, scale = 4)
    private BigDecimal shippingFee;

    @Column(name = "free_shipping_threshold", precision = 19, scale = 4)
    private BigDecimal freeShippingThreshold;

    @Column(name = "estimated_days_min", nullable = false)
    private int estimatedDaysMin;

    @Column(name = "estimated_days_max", nullable = false)
    private int estimatedDaysMax;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ShippingZone() {
    }

    private ShippingZone(
            UUID id,
            String code,
            String nameAr,
            String nameEn,
            String citiesCsv,
            BigDecimal shippingFee,
            BigDecimal freeShippingThreshold,
            int estimatedDaysMin,
            int estimatedDaysMax,
            int sortOrder,
            boolean active,
            Instant now
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.createdAt = Objects.requireNonNull(now, "createdAt is required");
        update(code, nameAr, nameEn, citiesCsv, shippingFee, freeShippingThreshold, estimatedDaysMin, estimatedDaysMax, sortOrder, active, now);
    }

    public static ShippingZone create(
            String code,
            String nameAr,
            String nameEn,
            String citiesCsv,
            BigDecimal shippingFee,
            BigDecimal freeShippingThreshold,
            int estimatedDaysMin,
            int estimatedDaysMax,
            int sortOrder,
            boolean active,
            Instant now
    ) {
        return new ShippingZone(
                UUID.randomUUID(), code, nameAr, nameEn, citiesCsv, shippingFee, freeShippingThreshold,
                estimatedDaysMin, estimatedDaysMax, sortOrder, active, now
        );
    }

    public void update(
            String code,
            String nameAr,
            String nameEn,
            String citiesCsv,
            BigDecimal shippingFee,
            BigDecimal freeShippingThreshold,
            int estimatedDaysMin,
            int estimatedDaysMax,
            int sortOrder,
            boolean active,
            Instant now
    ) {
        this.code = requireNonBlank(code, "code").toUpperCase(Locale.ROOT).replaceAll("\\s+", "_");
        this.nameAr = requireNonBlank(nameAr, "nameAr");
        this.nameEn = (nameEn == null || nameEn.isBlank()) ? null : nameEn.trim();
        this.citiesCsv = requireNonBlank(citiesCsv, "citiesCsv");
        if (shippingFee == null || shippingFee.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("shippingFee must be >= 0");
        }
        this.shippingFee = shippingFee.setScale(4, RoundingMode.HALF_UP);
        this.freeShippingThreshold = freeShippingThreshold == null
                ? null
                : freeShippingThreshold.max(BigDecimal.ZERO).setScale(4, RoundingMode.HALF_UP);
        int minD = Math.max(1, estimatedDaysMin);
        int maxD = Math.max(minD, estimatedDaysMax);
        this.estimatedDaysMin = minD;
        this.estimatedDaysMax = maxD;
        this.sortOrder = sortOrder;
        this.active = active;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public String resolveName(String locale) {
        if ("en".equalsIgnoreCase(locale) && nameEn != null && !nameEn.isBlank()) {
            return nameEn;
        }
        return nameAr;
    }

    public List<String> parsedCities() {
        return Arrays.stream(citiesCsv.split("[,،\n]+"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    public boolean matchesCity(String rawCity) {
        if (rawCity == null || rawCity.isBlank()) {
            return false;
        }
        String needle = rawCity.trim().toLowerCase(Locale.ROOT);
        if (code.toLowerCase(Locale.ROOT).equals(needle)
                || nameAr.toLowerCase(Locale.ROOT).contains(needle)
                || (nameEn != null && nameEn.toLowerCase(Locale.ROOT).contains(needle))) {
            return true;
        }
        for (String token : parsedCities()) {
            String lowerToken = token.toLowerCase(Locale.ROOT);
            if (needle.contains(lowerToken) || lowerToken.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    public String estimatedDeliveryRange() {
        return estimatedDaysMin == estimatedDaysMax
                ? String.valueOf(estimatedDaysMin)
                : estimatedDaysMin + "-" + estimatedDaysMax;
    }

    public UUID getId() { return id; }
    public String getCode() { return code; }
    public String getNameAr() { return nameAr; }
    public String getNameEn() { return nameEn; }
    public String getCitiesCsv() { return citiesCsv; }
    public BigDecimal getShippingFee() { return shippingFee; }
    public BigDecimal getFreeShippingThreshold() { return freeShippingThreshold; }
    public int getEstimatedDaysMin() { return estimatedDaysMin; }
    public int getEstimatedDaysMax() { return estimatedDaysMax; }
    public int getSortOrder() { return sortOrder; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    private static String requireNonBlank(String val, String field) {
        if (val == null || val.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return val.trim();
    }
}