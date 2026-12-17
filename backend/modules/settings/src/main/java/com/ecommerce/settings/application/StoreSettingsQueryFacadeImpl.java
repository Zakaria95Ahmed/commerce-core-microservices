package com.ecommerce.settings.application;

import com.ecommerce.settings.api.StoreSettingsQueryFacade;
import com.ecommerce.settings.domain.entity.StoreSettings;
import com.ecommerce.settings.infrastructure.persistence.StoreSettingsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class StoreSettingsQueryFacadeImpl implements StoreSettingsQueryFacade {

    private final StoreSettingsRepository repository;

    public StoreSettingsQueryFacadeImpl(StoreSettingsRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public StorePricingRules getPricingRules() {
        StoreSettings settings = repository.findById(StoreSettings.SINGLETON_ID)
                .orElseGet(() -> StoreSettings.createDefault(Instant.now()));
        return new StorePricingRules(
                settings.getFreeShippingThreshold(),
                settings.getFlatShippingFee(),
                settings.getVatRatePercent()
        );
    }
}