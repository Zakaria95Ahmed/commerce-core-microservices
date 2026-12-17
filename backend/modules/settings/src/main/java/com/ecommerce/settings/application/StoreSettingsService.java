package com.ecommerce.settings.application;

import com.ecommerce.settings.domain.entity.StoreSettings;
import com.ecommerce.settings.infrastructure.persistence.StoreSettingsRepository;
import com.ecommerce.settings.web.dto.StoreSettingsDtos.StoreSettingsResponse;
import com.ecommerce.settings.web.dto.StoreSettingsDtos.UpdateStoreSettingsRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class StoreSettingsService {

    private final StoreSettingsRepository repository;

    public StoreSettingsService(StoreSettingsRepository repository) {
        this.repository = repository;
    }

    public StoreSettingsResponse getSettings(String acceptLanguage) {
        StoreSettings entity = repository.findById(StoreSettings.SINGLETON_ID)
                .orElseGet(() -> StoreSettings.createDefault(Instant.now()));
        return toResponse(entity, normalizeLocale(acceptLanguage));
    }

    @Transactional
    public StoreSettingsResponse updateSettings(UpdateStoreSettingsRequest req, String acceptLanguage) {
        StoreSettings entity = repository.findById(StoreSettings.SINGLETON_ID)
                .orElseGet(() -> StoreSettings.createDefault(Instant.now()));

        entity.update(
                req.storeNameAr(),
                req.storeNameEn(),
                req.taglineAr(),
                req.taglineEn(),
                req.supportEmail(),
                req.supportPhone(),
                req.whatsappNumber(),
                req.defaultLocale(),
                req.defaultCurrency(),
                req.themePreset(),
                req.themeMode(),
                req.primaryColor(),
                req.accentColor(),
                req.freeShippingThreshold(),
                req.flatShippingFee(),
                req.vatRatePercent(),
                Instant.now()
        );
        StoreSettings saved = repository.save(entity);
        return toResponse(saved, normalizeLocale(acceptLanguage));
    }

    private static StoreSettingsResponse toResponse(StoreSettings s, String locale) {
        boolean isEn = "en".equals(locale);
        return new StoreSettingsResponse(
                isEn ? s.getStoreNameEn() : s.getStoreNameAr(),
                s.getStoreNameAr(),
                s.getStoreNameEn(),
                isEn ? s.getTaglineEn() : s.getTaglineAr(),
                s.getTaglineAr(),
                s.getTaglineEn(),
                s.getSupportEmail(),
                s.getSupportPhone(),
                s.getWhatsappNumber(),
                s.getDefaultLocale(),
                s.getDefaultCurrency(),
                s.getThemePreset(),
                s.getThemeMode(),
                s.getPrimaryColor(),
                s.getAccentColor(),
                s.getFreeShippingThreshold(),
                s.getFlatShippingFee(),
                s.getVatRatePercent(),
                s.getUpdatedAt()
        );
    }

    private static String normalizeLocale(String acceptLanguage) {
        if (acceptLanguage == null || acceptLanguage.isBlank()) {
            return "ar";
        }
        return acceptLanguage.split(",")[0].trim().toLowerCase(Locale.ROOT).startsWith("en") ? "en" : "ar";
    }
}