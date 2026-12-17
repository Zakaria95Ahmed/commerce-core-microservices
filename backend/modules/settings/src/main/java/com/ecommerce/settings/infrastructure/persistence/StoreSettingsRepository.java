package com.ecommerce.settings.infrastructure.persistence;

import com.ecommerce.settings.domain.entity.StoreSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoreSettingsRepository extends JpaRepository<StoreSettings, Long> {
}