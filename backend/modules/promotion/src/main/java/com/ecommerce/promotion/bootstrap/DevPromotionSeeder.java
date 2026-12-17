package com.ecommerce.promotion.bootstrap;

import com.ecommerce.promotion.domain.entity.Coupon;
import com.ecommerce.promotion.domain.model.DiscountType;
import com.ecommerce.promotion.infrastructure.persistence.CouponRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
@Profile("dev")
public class DevPromotionSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevPromotionSeeder.class);
    private final CouponRepository couponRepository;

    public DevPromotionSeeder(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Instant now = Instant.now();
        if (!couponRepository.existsByCodeIgnoreCase("WELCOME10")) {
            couponRepository.save(Coupon.create(
                    "WELCOME10",
                    "خصم ترحيبي 10% (بحد أقصى 500 ج.م)",
                    "Welcome 10% Off (up to 500 EGP)",
                    DiscountType.PERCENTAGE,
                    new BigDecimal("10"),
                    "EGP",
                    new BigDecimal("500"),
                    new BigDecimal("500"),
                    500,
                    now.minus(1, ChronoUnit.DAYS),
                    now.plus(365, ChronoUnit.DAYS),
                    now
            ));
        }
        if (!couponRepository.existsByCodeIgnoreCase("SAVE150")) {
            couponRepository.save(Coupon.create(
                    "SAVE150",
                    "خصم فوري 150 جنيه للطلبات فوق 1500 جنيه",
                    "Instant 150 EGP Off orders above 1500 EGP",
                    DiscountType.FIXED_AMOUNT,
                    new BigDecimal("150"),
                    "EGP",
                    new BigDecimal("1500"),
                    null,
                    200,
                    now.minus(1, ChronoUnit.DAYS),
                    now.plus(180, ChronoUnit.DAYS),
                    now
            ));
            log.info("Seeded dev coupons WELCOME10 and SAVE150.");
        }
    }
}