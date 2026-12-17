package com.ecommerce.sharedkernel.money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable Money Value Object backed by BigDecimal and ISO 4217 currency code.
 * Storage precision is NUMERIC(19,4); rounding uses HALF_UP at explicit accounting boundaries only.
 */
public record Money(BigDecimal amount, String currencyCode) {

    public static final String DEFAULT_CURRENCY = "EGP";
    public static final int STORAGE_SCALE = 4;

    public static final Set<String> PRESET_CURRENCIES = Set.of(
            "EGP", "SAR", "AED", "KWD", "BHD", "OMR", "QAR", "JOD",
            "LYD", "TND", "MAD", "DZD", "IQD", "USD", "TRY", "GBP", "EUR"
    );

    public Money {
        Objects.requireNonNull(amount, "Money amount must not be null");
        Objects.requireNonNull(currencyCode, "Currency code must not be null");

        String normalized = currencyCode.trim().toUpperCase(Locale.ROOT);
        if (normalized.length() != 3) {
            throw new IllegalArgumentException("Currency code must be a 3-letter ISO 4217 code: " + currencyCode);
        }
        // Validate against ISO 4217 via java.util.Currency
        Currency.getInstance(normalized);
        currencyCode = normalized;
    }

    public static Money of(BigDecimal amount, String currencyCode) {
        return new Money(amount, currencyCode);
    }

    public static Money of(String decimalAmount, String currencyCode) {
        Objects.requireNonNull(decimalAmount, "Decimal amount string must not be null");
        return new Money(new BigDecimal(decimalAmount.trim()), currencyCode);
    }

    public static Money zero(String currencyCode) {
        return new Money(BigDecimal.ZERO, currencyCode);
    }

    public Currency currency() {
        return Currency.getInstance(currencyCode);
    }

    public int fractionDigits() {
        int digits = currency().getDefaultFractionDigits();
        return Math.max(digits, 0);
    }

    public Money add(Money other) {
        requireSameCurrency(other);
        return new Money(this.amount.add(other.amount), this.currencyCode);
    }

    public Money subtract(Money other) {
        requireSameCurrency(other);
        return new Money(this.amount.subtract(other.amount), this.currencyCode);
    }

    public Money multiply(BigDecimal factor) {
        Objects.requireNonNull(factor, "Multiplication factor must not be null");
        return new Money(this.amount.multiply(factor), this.currencyCode);
    }

    public Money roundToCurrencyScale() {
        return new Money(this.amount.setScale(fractionDigits(), RoundingMode.HALF_UP), this.currencyCode);
    }

    public Money normalizeForStorage() {
        return new Money(this.amount.setScale(STORAGE_SCALE, RoundingMode.HALF_UP), this.currencyCode);
    }

    public String toDecimalString() {
        return roundToCurrencyScale().amount().toPlainString();
    }

    public boolean isNegative() {
        return this.amount.compareTo(BigDecimal.ZERO) < 0;
    }

    private void requireSameCurrency(Money other) {
        Objects.requireNonNull(other, "Other Money operand must not be null");
        if (!this.currencyCode.equals(other.currencyCode)) {
            throw new IllegalArgumentException(
                    "Currency mismatch: cannot combine " + this.currencyCode + " and " + other.currencyCode
            );
        }
    }
}