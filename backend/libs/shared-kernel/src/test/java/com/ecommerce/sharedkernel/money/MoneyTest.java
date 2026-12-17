package com.ecommerce.sharedkernel.money;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    private final MoneyMapper mapper = Mappers.getMapper(MoneyMapper.class);

    @Test
    void shouldUseIso4217FractionDigitsPerCurrency() {
        Money egp = Money.of("100.005", "egp");
        Money kwd = Money.of("10.0005", "KWD");
        Money jpy = Money.of("150.6", "JPY");

        assertThat(egp.currencyCode()).isEqualTo("EGP");
        assertThat(egp.fractionDigits()).isEqualTo(2);
        assertThat(egp.toDecimalString()).isEqualTo("100.01");

        assertThat(kwd.fractionDigits()).isEqualTo(3);
        assertThat(kwd.toDecimalString()).isEqualTo("10.001");

        assertThat(jpy.fractionDigits()).isEqualTo(0);
        assertThat(jpy.toDecimalString()).isEqualTo("151");
    }

    @Test
    void shouldRejectCurrencyMismatchOnArithmetic() {
        Money egp = Money.of("50.00", "EGP");
        Money sar = Money.of("50.00", "SAR");

        assertThatThrownBy(() -> egp.add(sar))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Currency mismatch");
    }

    @Test
    void shouldMapMoneyToDtoAndBackViaMapStruct() {
        Money original = Money.of(new BigDecimal("249.50"), "SAR");

        MoneyDto dto = mapper.toDto(original);
        assertThat(dto.amount()).isEqualTo("249.50");
        assertThat(dto.currency()).isEqualTo("SAR");

        Money restored = mapper.toDomain(dto);
        assertThat(restored.currencyCode()).isEqualTo("SAR");
        assertThat(restored.amount()).isEqualByComparingTo("249.50");
    }
}