package com.ecommerce.promotion.application;

import com.ecommerce.promotion.domain.entity.Coupon;
import com.ecommerce.promotion.infrastructure.persistence.CouponRepository;
import com.ecommerce.promotion.web.dto.PromotionDtos.CouponResponse;
import com.ecommerce.promotion.web.dto.PromotionDtos.SaveCouponRequest;
import com.ecommerce.promotion.web.dto.PromotionDtos.ValidateCouponRequest;
import com.ecommerce.promotion.web.dto.PromotionDtos.ValidateCouponResponse;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class PromotionService {

    private final CouponRepository couponRepository;

    public PromotionService(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }

    public List<CouponResponse> listAll(String acceptLanguage) {
        String locale = normalizeLocale(acceptLanguage);
        return couponRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(c -> toResponse(c, locale))
                .toList();
    }

    public ValidateCouponResponse validate(ValidateCouponRequest req, String acceptLanguage) {
        String locale = normalizeLocale(acceptLanguage);
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        Coupon coupon = couponRepository.findByCodeIgnoreCase(code).orElse(null);

        if (coupon == null) {
            return invalid(code, req.subtotalAmount(), req.currencyCode(), "COUPON_NOT_FOUND");
        }
        Instant now = Instant.now();
        if (!coupon.isValidAt(now)) {
            return invalid(code, req.subtotalAmount(), req.currencyCode(), "COUPON_INACTIVE_OR_EXPIRED");
        }
        if (!coupon.getCurrencyCode().equalsIgnoreCase(req.currencyCode())) {
            return invalid(code, req.subtotalAmount(), req.currencyCode(), "COUPON_CURRENCY_MISMATCH");
        }
        if (req.subtotalAmount().compareTo(coupon.getMinOrderAmount()) < 0) {
            return invalid(code, req.subtotalAmount(), req.currencyCode(), "COUPON_MIN_ORDER_NOT_MET");
        }

        BigDecimal discount = coupon.calculateDiscount(req.subtotalAmount());
        BigDecimal finalSub = req.subtotalAmount().subtract(discount).setScale(4, RoundingMode.HALF_UP);
        return new ValidateCouponResponse(
                true,
                coupon.getCode(),
                coupon.resolveTitle(locale),
                coupon.getDiscountType(),
                coupon.getDiscountValue(),
                discount,
                finalSub,
                coupon.getCurrencyCode(),
                null
        );
    }

    @Transactional
    public CouponResponse create(SaveCouponRequest req, String acceptLanguage) {
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (couponRepository.existsByCodeIgnoreCase(code)) {
            throw new DomainException(HttpStatus.CONFLICT, "COUPON_ALREADY_EXISTS", "Coupon code already exists");
        }
        Instant now = Instant.now();
        Coupon coupon = Coupon.create(
                code,
                req.titleAr(),
                req.titleEn(),
                req.discountType(),
                req.discountValue(),
                req.currencyCode(),
                req.minOrderAmount(),
                req.maxDiscountAmount(),
                req.usageLimit(),
                req.startsAt(),
                req.endsAt(),
                now
        );
        if (!req.active()) {
            coupon.updateDetails(
                    req.titleAr(), req.titleEn(), req.discountType(), req.discountValue(),
                    req.currencyCode(), req.minOrderAmount(), req.maxDiscountAmount(),
                    req.usageLimit(), req.startsAt(), req.endsAt(), false, now
            );
        }
        Coupon saved = couponRepository.save(coupon);
        return toResponse(saved, normalizeLocale(acceptLanguage));
    }

    @Transactional
    public CouponResponse update(UUID id, SaveCouponRequest req, String acceptLanguage) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "COUPON_NOT_FOUND", "Coupon not found"));

        coupon.updateDetails(
                req.titleAr(),
                req.titleEn(),
                req.discountType(),
                req.discountValue(),
                req.currencyCode(),
                req.minOrderAmount(),
                req.maxDiscountAmount(),
                req.usageLimit(),
                req.startsAt(),
                req.endsAt(),
                req.active(),
                Instant.now()
        );
        Coupon saved = couponRepository.save(coupon);
        return toResponse(saved, normalizeLocale(acceptLanguage));
    }

    @Transactional
    public void delete(UUID id) {
        if (!couponRepository.existsById(id)) {
            throw new DomainException(HttpStatus.NOT_FOUND, "COUPON_NOT_FOUND", "Coupon not found");
        }
        couponRepository.deleteById(id);
    }

    private static ValidateCouponResponse invalid(String code, BigDecimal subtotal, String currency, String reason) {
        return new ValidateCouponResponse(
                false,
                code,
                null,
                null,
                null,
                BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP),
                subtotal.setScale(4, RoundingMode.HALF_UP),
                currency.toUpperCase(Locale.ROOT),
                reason
        );
    }

    private static CouponResponse toResponse(Coupon c, String locale) {
        return new CouponResponse(
                c.getId(),
                c.getCode(),
                c.resolveTitle(locale),
                c.getTitleAr(),
                c.getTitleEn(),
                c.getDiscountType(),
                c.getDiscountValue(),
                c.getCurrencyCode(),
                c.getMinOrderAmount(),
                c.getMaxDiscountAmount(),
                c.getUsageLimit(),
                c.getUsedCount(),
                c.getStartsAt(),
                c.getEndsAt(),
                c.isActive(),
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }

    private static String normalizeLocale(String acceptLanguage) {
        if (acceptLanguage == null || acceptLanguage.isBlank()) {
            return "ar";
        }
        return acceptLanguage.split(",")[0].trim().toLowerCase(Locale.ROOT).startsWith("en") ? "en" : "ar";
    }
}