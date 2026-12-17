package com.ecommerce.currency.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "currency_rate", schema = "currency")
public class CurrencyRate {

    @Id
    @Column(name = "code", nullable = false, length = 3)
    private String code;

    @Column(name = "name_ar", nullable = false, length = 80)
    private String nameAr;

    @Column(name = "name_en", nullable = false, length = 80)
    private String nameEn;

    @Column(name = "symbol_ar", nullable = false, length = 16)
    private String symbolAr;

    @Column(name = "symbol_en", nullable = false, length = 16)
    private String symbolEn;

    @Column(name = "decimal_places", nullable = false)
    private int decimalPlaces;

    @Column(name = "rate_from_base", nullable = false, precision = 19, scale = 6)
    private BigDecimal rateFromBase;

    @Column(name = "base_currency", nullable = false)
    private boolean baseCurrency;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CurrencyRate() {
        // Required by JPA
    }

    public CurrencyRate(
            String code,
            String nameAr,
            String nameEn,
            String symbolAr,
            String symbolEn,
            int decimalPlaces,
            BigDecimal rateFromBase,
            boolean baseCurrency,
            boolean active,
            Instant updatedAt
    ) {
        this.code = Objects.requireNonNull(code, "code is required").toUpperCase();
        this.nameAr = Objects.requireNonNull(nameAr, "nameAr is required");
        this.nameEn = Objects.requireNonNull(nameEn, "nameEn is required");
        this.symbolAr = Objects.requireNonNull(symbolAr, "symbolAr is required");
        this.symbolEn = Objects.requireNonNull(symbolEn, "symbolEn is required");
        this.decimalPlaces = decimalPlaces;
        this.rateFromBase = Objects.requireNonNull(rateFromBase, "rateFromBase is required").setScale(6, RoundingMode.HALF_UP);
        this.baseCurrency = baseCurrency;
        this.active = active;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt is required");
    }

    public void updateRate(BigDecimal newRateFromBase, boolean active, Instant now) {
        Objects.requireNonNull(newRateFromBase, "rateFromBase is required");
        if (newRateFromBase.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Exchange rate must be greater than zero");
        }
        if (this.baseCurrency) {
            if (newRateFromBase.compareTo(BigDecimal.ONE) != 0) {
                throw new IllegalArgumentException("Base currency exchange rate must remain 1.0");
            }
            if (!active) {
                throw new IllegalArgumentException("Base currency cannot be deactivated");
            }
        }
        this.rateFromBase = newRateFromBase.setScale(6, RoundingMode.HALF_UP);
        this.active = active;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public BigDecimal convertFromBase(BigDecimal baseAmount) {
        return baseAmount.multiply(this.rateFromBase).setScale(this.decimalPlaces, RoundingMode.HALF_UP);
    }

    public String getCode() { return code; }
    public String getNameAr() { return nameAr; }
    public String getNameEn() { return nameEn; }
    public String getSymbolAr() { return symbolAr; }
    public String getSymbolEn() { return symbolEn; }
    public int getDecimalPlaces() { return decimalPlaces; }
    public BigDecimal getRateFromBase() { return rateFromBase; }
    public boolean isBaseCurrency() { return baseCurrency; }
    public boolean isActive() { return active; }
    public Instant getUpdatedAt() { return updatedAt; }
}