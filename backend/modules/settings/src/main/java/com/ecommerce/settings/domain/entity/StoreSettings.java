package com.ecommerce.settings.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

@Entity
@Table(name = "store_settings", schema = "settings")
public class StoreSettings {

    public static final Long SINGLETON_ID = 1L;
    private static final Pattern HEX_COLOR = Pattern.compile("^#[0-9a-fA-F]{6}$");

    @Id
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "store_name_ar", nullable = false, length = 160)
    private String storeNameAr;

    @Column(name = "store_name_en", nullable = false, length = 160)
    private String storeNameEn;

    @Column(name = "tagline_ar", length = 255)
    private String taglineAr;

    @Column(name = "tagline_en", length = 255)
    private String taglineEn;

    @Column(name = "support_email", nullable = false, length = 180)
    private String supportEmail;

    @Column(name = "support_phone", nullable = false, length = 40)
    private String supportPhone;

    @Column(name = "whatsapp_number", length = 40)
    private String whatsappNumber;

    @Column(name = "default_locale", nullable = false, length = 10)
    private String defaultLocale;

    @Column(name = "default_currency", nullable = false, length = 3)
    private String defaultCurrency;

    @Column(name = "theme_preset", nullable = false, length = 40)
    private String themePreset;

    @Column(name = "theme_mode", nullable = false, length = 16)
    private String themeMode;

    @Column(name = "primary_color", nullable = false, length = 16)
    private String primaryColor;

    @Column(name = "accent_color", nullable = false, length = 16)
    private String accentColor;

    @Column(name = "free_shipping_threshold", nullable = false, precision = 19, scale = 4)
    private BigDecimal freeShippingThreshold;

    @Column(name = "flat_shipping_fee", nullable = false, precision = 19, scale = 4)
    private BigDecimal flatShippingFee;

    @Column(name = "vat_rate_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal vatRatePercent;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected StoreSettings() {
        // Required by JPA
    }

    public static StoreSettings createDefault(Instant now) {
        StoreSettings s = new StoreSettings();
        s.id = SINGLETON_ID;
        s.update(
                "المتجر الإلكتروني الذكي",
                "Smart Tech Store",
                "أفضل الأجهزة الإلكترونية بأعلى جودة",
                "Top tech devices with fast delivery",
                "support@store.eg",
                "+201004810818",
                "+201004810818",
                "ar",
                "EGP",
                "classic-red",
                "light",
                "#c81e1e",
                "#15803d",
                new BigDecimal("2000.0000"),
                new BigDecimal("75.0000"),
                new BigDecimal("14.00"),
                now
        );
        return s;
    }

    public void update(
            String storeNameAr,
            String storeNameEn,
            String taglineAr,
            String taglineEn,
            String supportEmail,
            String supportPhone,
            String whatsappNumber,
            String defaultLocale,
            String defaultCurrency,
            String themePreset,
            String themeMode,
            String primaryColor,
            String accentColor,
            BigDecimal freeShippingThreshold,
            BigDecimal flatShippingFee,
            BigDecimal vatRatePercent,
            Instant now
    ) {
        this.storeNameAr = requireNonBlank(storeNameAr, "storeNameAr");
        this.storeNameEn = requireNonBlank(storeNameEn, "storeNameEn");
        this.taglineAr = trimOrNull(taglineAr);
        this.taglineEn = trimOrNull(taglineEn);
        this.supportEmail = requireNonBlank(supportEmail, "supportEmail");
        this.supportPhone = requireNonBlank(supportPhone, "supportPhone");
        this.whatsappNumber = trimOrNull(whatsappNumber);
        this.defaultLocale = "en".equalsIgnoreCase(defaultLocale) ? "en" : "ar";
        this.defaultCurrency = requireNonBlank(defaultCurrency, "defaultCurrency").toUpperCase(Locale.ROOT);
        this.themePreset = requireNonBlank(themePreset, "themePreset").toLowerCase(Locale.ROOT);
        this.themeMode = ("dark".equalsIgnoreCase(themeMode) || "system".equalsIgnoreCase(themeMode))
                ? themeMode.toLowerCase(Locale.ROOT)
                : "light";
        this.primaryColor = validateHex(primaryColor, "primaryColor");
        this.accentColor = validateHex(accentColor, "accentColor");
        if (freeShippingThreshold.compareTo(BigDecimal.ZERO) < 0 || flatShippingFee.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Shipping values cannot be negative");
        }
        if (vatRatePercent.compareTo(BigDecimal.ZERO) < 0 || vatRatePercent.compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException("VAT rate must be between 0 and 100");
        }
        this.freeShippingThreshold = freeShippingThreshold.setScale(4, RoundingMode.HALF_UP);
        this.flatShippingFee = flatShippingFee.setScale(4, RoundingMode.HALF_UP);
        this.vatRatePercent = vatRatePercent.setScale(2, RoundingMode.HALF_UP);
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public Long getId() { return id; }
    public String getStoreNameAr() { return storeNameAr; }
    public String getStoreNameEn() { return storeNameEn; }
    public String getTaglineAr() { return taglineAr; }
    public String getTaglineEn() { return taglineEn; }
    public String getSupportEmail() { return supportEmail; }
    public String getSupportPhone() { return supportPhone; }
    public String getWhatsappNumber() { return whatsappNumber; }
    public String getDefaultLocale() { return defaultLocale; }
    public String getDefaultCurrency() { return defaultCurrency; }
    public String getThemePreset() { return themePreset; }
    public String getThemeMode() { return themeMode; }
    public String getPrimaryColor() { return primaryColor; }
    public String getAccentColor() { return accentColor; }
    public BigDecimal getFreeShippingThreshold() { return freeShippingThreshold; }
    public BigDecimal getFlatShippingFee() { return flatShippingFee; }
    public BigDecimal getVatRatePercent() { return vatRatePercent; }
    public Instant getUpdatedAt() { return updatedAt; }

    private static String validateHex(String value, String field) {
        String clean = requireNonBlank(value, field);
        if (!HEX_COLOR.matcher(clean).matches()) {
            throw new IllegalArgumentException(field + " must be a valid 6-digit hex color (e.g. #c81e1e)");
        }
        return clean.toLowerCase(Locale.ROOT);
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }

    private static String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}