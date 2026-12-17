package com.ecommerce.settings;

import com.ecommerce.settings.domain.entity.StoreSettings;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StoreSettingsTest {

    @Test
    void shouldValidateHexColorOnUpdate() {
        StoreSettings settings = StoreSettings.createDefault(Instant.now());
        assertThat(settings.getPrimaryColor()).isEqualTo("#c81e1e");

        assertThatThrownBy(() -> settings.update(
                "متجر", "Store", null, null,
                "s@store.eg", "0100", null, "ar", "EGP",
                "custom", "light", "not-a-color", "#15803d",
                new BigDecimal("2000"), new BigDecimal("75"), new BigDecimal("14"), Instant.now()
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("hex color");
    }
}