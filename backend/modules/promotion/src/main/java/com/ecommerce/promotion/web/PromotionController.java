package com.ecommerce.promotion.web;

import com.ecommerce.promotion.application.PromotionService;
import com.ecommerce.promotion.web.dto.PromotionDtos.CouponResponse;
import com.ecommerce.promotion.web.dto.PromotionDtos.SaveCouponRequest;
import com.ecommerce.promotion.web.dto.PromotionDtos.ValidateCouponRequest;
import com.ecommerce.promotion.web.dto.PromotionDtos.ValidateCouponResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class PromotionController {

    private final PromotionService promotionService;

    public PromotionController(PromotionService promotionService) {
        this.promotionService = promotionService;
    }

    @PostMapping("/api/v1/promotions/validate")
    public ValidateCouponResponse validateCoupon(
            @Valid @RequestBody ValidateCouponRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return promotionService.validate(request, acceptLanguage);
    }

    @GetMapping("/api/v1/admin/promotions")
    @PreAuthorize("hasAuthority('promotion:manage')")
    public List<CouponResponse> listCoupons(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return promotionService.listAll(acceptLanguage);
    }

    @PostMapping("/api/v1/admin/promotions")
    @PreAuthorize("hasAuthority('promotion:manage')")
    public ResponseEntity<CouponResponse> createCoupon(
            @Valid @RequestBody SaveCouponRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(promotionService.create(request, acceptLanguage));
    }

    @PutMapping("/api/v1/admin/promotions/{id}")
    @PreAuthorize("hasAuthority('promotion:manage')")
    public CouponResponse updateCoupon(
            @PathVariable("id") UUID id,
            @Valid @RequestBody SaveCouponRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return promotionService.update(id, request, acceptLanguage);
    }

    @DeleteMapping("/api/v1/admin/promotions/{id}")
    @PreAuthorize("hasAuthority('promotion:manage')")
    public ResponseEntity<Void> deleteCoupon(@PathVariable("id") UUID id) {
        promotionService.delete(id);
        return ResponseEntity.noContent().build();
    }
}