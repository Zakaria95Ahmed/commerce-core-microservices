package com.ecommerce.settings.web.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public final class StoreSettingsDtos {

    private StoreSettingsDtos() {
    }

    public record StoreSettingsResponse(
            String storeName,
            String storeNameAr,
            String storeNameEn,
            String tagline,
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
            Instant updatedAt
    ) {
    }

    public record UpdateStoreSettingsRequest(
            @NotBlank @Size(max = 160) String storeNameAr,
            @NotBlank @Size(max = 160) String storeNameEn,
            @Size(max = 255) String taglineAr,
            @Size(max = 255) String taglineEn,
            @NotBlank @Email @Size(max = 180) String supportEmail,
            @NotBlank @Size(max = 40) String supportPhone,
            @Size(max = 40) String whatsappNumber,
            @NotBlank String defaultLocale,
            @NotBlank @Size(min = 3, max = 3) String defaultCurrency,
            @NotBlank @Size(max = 40) String themePreset,
            @NotBlank String themeMode,
            @NotBlank @Pattern(regexp = "^#[0-9a-fA-F]{6}$") String primaryColor,
            @NotBlank @Pattern(regexp = "^#[0-9a-fA-F]{6}$") String accentColor,
            @NotNull @DecimalMin("0.00") BigDecimal freeShippingThreshold,
            @NotNull @DecimalMin("0.00") BigDecimal flatShippingFee,
            @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal vatRatePercent
    ) {
    }
}