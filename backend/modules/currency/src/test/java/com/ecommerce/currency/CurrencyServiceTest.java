package com.ecommerce.currency;

import com.ecommerce.currency.domain.entity.CurrencyRate;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CurrencyServiceTest {

    @Test
    void shouldConvertBaseAmountRespectingCurrencyDecimalPlaces() {
        CurrencyRate kwd = new CurrencyRate(
                "KWD", "دينار كويتي", "Kuwaiti Dinar", "د.ك", "KWD",
                3, new BigDecimal("0.006150"), false, true, Instant.now()
        );
        assertThat(kwd.convertFromBase(new BigDecimal("1000.00"))).isEqualByComparingTo("6.150");
    }

    @Test
    void shouldPreventDeactivatingBaseCurrency() {
        CurrencyRate egp = new CurrencyRate(
                "EGP", "جنيه مصري", "Egyptian Pound", "ج.م", "EGP",
                2, BigDecimal.ONE, true, true, Instant.now()
        );
        assertThatThrownBy(() -> egp.updateRate(BigDecimal.ONE, false, Instant.now()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Base currency cannot be deactivated");
    }
}