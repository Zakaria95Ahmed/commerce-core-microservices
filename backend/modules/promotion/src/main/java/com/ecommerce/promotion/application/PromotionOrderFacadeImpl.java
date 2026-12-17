package com.ecommerce.promotion.application;

import com.ecommerce.promotion.api.PromotionOrderFacade;
import com.ecommerce.promotion.domain.entity.Coupon;
import com.ecommerce.promotion.infrastructure.persistence.CouponRepository;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;

@Service
public class PromotionOrderFacadeImpl implements PromotionOrderFacade {

    private final CouponRepository couponRepository;

    public PromotionOrderFacadeImpl(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }

    @Override
    @Transactional
    public RedeemedCoupon redeemCoupon(String code, BigDecimal orderSubtotal, String currencyCode) {
        String cleanCode = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        Coupon coupon = couponRepository.findByCodeIgnoreCase(cleanCode)
                .orElseThrow(() -> new DomainException(HttpStatus.BAD_REQUEST, "COUPON_NOT_FOUND", "Coupon code not found"));

        Instant now = Instant.now();
        if (!coupon.isValidAt(now)) {
            throw new DomainException(HttpStatus.CONFLICT, "COUPON_INACTIVE_OR_EXPIRED", "Coupon is inactive, expired, or usage limit reached");
        }
        if (!coupon.getCurrencyCode().equalsIgnoreCase(currencyCode)) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "COUPON_CURRENCY_MISMATCH", "Coupon currency does not match order currency");
        }
        if (orderSubtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "COUPON_MIN_ORDER_NOT_MET", "Order subtotal is below coupon minimum");
        }

        BigDecimal discount = coupon.calculateDiscount(orderSubtotal);
        coupon.recordRedemption(now);
        couponRepository.save(coupon);
        return new RedeemedCoupon(coupon.getCode(), discount);
    }
}