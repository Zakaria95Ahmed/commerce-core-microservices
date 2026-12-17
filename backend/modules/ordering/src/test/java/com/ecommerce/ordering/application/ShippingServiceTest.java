package com.ecommerce.ordering.application;

import com.ecommerce.ordering.api.OrderIntegrationPorts.OrderPricingConfigPort;
import com.ecommerce.ordering.api.OrderIntegrationPorts.OrderPricingConfigPort.PricingRules;
import com.ecommerce.ordering.domain.entity.ShippingCarrier;
import com.ecommerce.ordering.domain.entity.ShippingZone;
import com.ecommerce.ordering.infrastructure.persistence.ShippingCarrierRepository;
import com.ecommerce.ordering.infrastructure.persistence.ShippingZoneRepository;
import com.ecommerce.ordering.web.dto.ShippingDtos.ShippingQuoteResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ShippingServiceTest {

    @Test
    void shouldResolveDynamicZoneFeeThresholdAndFallbackGracefully() {
        ShippingZoneRepository zoneRepo = mock(ShippingZoneRepository.class);
        ShippingCarrierRepository carrierRepo = mock(ShippingCarrierRepository.class);
        OrderPricingConfigPort pricingPort = mock(OrderPricingConfigPort.class);

        ShippingZone delta = ShippingZone.create(
                "DELTA_ALEX", "الدلتا والشرقية", "Delta & Sharqia",
                "الشرقية,أبو كبير,الزقازيق,الإسكندرية,Sharqia",
                new BigDecimal("65.00"), new BigDecimal("2000.00"), 2, 3, 1, true, Instant.now()
        );
        when(zoneRepo.findAllByActiveTrueOrderBySortOrderAscNameArAsc()).thenReturn(List.of(delta));

        PricingRules defaults = new PricingRules(
                new BigDecimal("1500.00"), new BigDecimal("75.00"), new BigDecimal("14.00")
        );
        when(pricingPort.getPricingRules()).thenReturn(defaults);

        ShippingService service = new ShippingService(zoneRepo, carrierRepo, pricingPort);

        // Matched city below free threshold
        ShippingQuoteResponse quote1 = service.quoteShipping("أبو كبير - الشرقية", new BigDecimal("900.00"), "ar");
        assertThat(quote1.matchedZone()).isTrue();
        assertThat(quote1.zoneCode()).isEqualTo("DELTA_ALEX");
        assertThat(quote1.shippingFee()).isEqualByComparingTo("65.00");
        assertThat(quote1.freeShippingApplied()).isFalse();
        assertThat(quote1.estimatedDeliveryDays()).isEqualTo("2-3");

        // Matched city above zone free threshold
        ShippingQuoteResponse quote2 = service.quoteShipping("الشرقية", new BigDecimal("2500.00"), "en");
        assertThat(quote2.freeShippingApplied()).isTrue();
        assertThat(quote2.shippingFee()).isEqualByComparingTo("0.00");
        assertThat(quote2.zoneName()).isEqualTo("Delta & Sharqia");

        // Unmatched city falls back to global store settings
        ShippingQuoteResponse fallback = service.quoteShipping("Matrouh", new BigDecimal("500.00"), "en");
        assertThat(fallback.matchedZone()).isFalse();
        assertThat(fallback.shippingFee()).isEqualByComparingTo("75.00");

        // Carrier tracking URL generation
        ShippingCarrier bosta = ShippingCarrier.create(
                "BOSTA", "بوسطة", "Bosta",
                "https://bosta.co/tracking-shipment/?shipment-num={trackingNumber}",
                "16154", true, Instant.now()
        );
        assertThat(bosta.buildTrackingUrl("AWB-9988"))
                .isEqualTo("https://bosta.co/tracking-shipment/?shipment-num=AWB-9988");
    }
}