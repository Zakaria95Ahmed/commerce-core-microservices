package com.ecommerce.promotion;

import com.ecommerce.promotion.application.PromotionService;
import com.ecommerce.promotion.domain.entity.Coupon;
import com.ecommerce.promotion.domain.model.DiscountType;
import com.ecommerce.promotion.infrastructure.persistence.CouponRepository;
import com.ecommerce.promotion.web.dto.PromotionDtos.ValidateCouponRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PromotionServiceTest {

    @Mock
    private CouponRepository couponRepository;

    private PromotionService service;

    @BeforeEach
    void setUp() {
        service = new PromotionService(couponRepository);
    }

    @Test
    void shouldCapPercentageDiscountAtMaxDiscountAmount() {
        Instant now = Instant.now();
        Coupon coupon = Coupon.create(
                "WELCOME10", "خصم 10%", "10% Off",
                DiscountType.PERCENTAGE, new BigDecimal("10"), "EGP",
                new BigDecimal("500"), new BigDecimal("300"), 100,
                now.minus(1, ChronoUnit.DAYS), now.plus(10, ChronoUnit.DAYS), now
        );
        when(couponRepository.findByCodeIgnoreCase("WELCOME10")).thenReturn(Optional.of(coupon));

        var result = service.validate(new ValidateCouponRequest("welcome10", new BigDecimal("5000.00"), "EGP"), "ar");

        assertThat(result.valid()).isTrue();
        assertThat(result.discountAmount()).isEqualByComparingTo("300.0000");
        assertThat(result.finalSubtotal()).isEqualByComparingTo("4700.0000");
    }

    @Test
    void shouldRejectWhenMinOrderAmountNotMet() {
        Instant now = Instant.now();
        Coupon coupon = Coupon.create(
                "SAVE150", "خصم 150", "150 Off",
                DiscountType.FIXED_AMOUNT, new BigDecimal("150"), "EGP",
                new BigDecimal("1500"), null, 100,
                now.minus(1, ChronoUnit.DAYS), now.plus(10, ChronoUnit.DAYS), now
        );
        when(couponRepository.findByCodeIgnoreCase("SAVE150")).thenReturn(Optional.of(coupon));

        var result = service.validate(new ValidateCouponRequest("SAVE150", new BigDecimal("1000.00"), "EGP"), "en");

        assertThat(result.valid()).isFalse();
        assertThat(result.reasonCode()).isEqualTo("COUPON_MIN_ORDER_NOT_MET");
        assertThat(result.discountAmount()).isEqualByComparingTo("0.0000");
    }
}