package com.ecommerce.catalog.web;

import com.ecommerce.catalog.application.ProductReviewService;
import com.ecommerce.catalog.domain.model.ProductReviewStatus;
import com.ecommerce.catalog.web.dto.ProductReviewDtos.AdminProductReviewResponse;
import com.ecommerce.catalog.web.dto.ProductReviewDtos.AdminReviewsOverviewResponse;
import com.ecommerce.catalog.web.dto.ProductReviewDtos.ModerateReviewRequest;
import com.ecommerce.catalog.web.dto.ProductReviewDtos.ProductReviewItemResponse;
import com.ecommerce.catalog.web.dto.ProductReviewDtos.ProductReviewsSummaryResponse;
import com.ecommerce.catalog.web.dto.ProductReviewDtos.SubmitProductReviewRequest;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedweb.error.DomainException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class ProductReviewController {

    private final ProductReviewService reviewService;

    public ProductReviewController(ProductReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/api/v1/catalog/products/{slug}/reviews")
    public ProductReviewsSummaryResponse getProductReviews(@PathVariable("slug") String slug) {
        AuthenticatedUser current = AuthenticatedUser.current().orElse(null);
        return reviewService.getPublicReviews(slug, current);
    }

    @PostMapping("/api/v1/catalog/products/{slug}/reviews")
    public ResponseEntity<ProductReviewItemResponse> submitProductReview(
            @PathVariable("slug") String slug,
            @Valid @RequestBody SubmitProductReviewRequest request
    ) {
        ProductReviewItemResponse res = reviewService.submitCustomerReview(slug, request, requireUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @DeleteMapping("/api/v1/catalog/products/{slug}/reviews/me")
    public ResponseEntity<Void> deleteMyReview(@PathVariable("slug") String slug) {
        reviewService.deleteMyReview(slug, requireUser());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/admin/catalog/reviews")
    @PreAuthorize("hasAuthority('product:read')")
    public AdminReviewsOverviewResponse listAdminReviews(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "status", required = false) ProductReviewStatus status,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return reviewService.listAdminReviews(q, status, acceptLanguage);
    }

    @PatchMapping("/api/v1/admin/catalog/reviews/{id}/moderate")
    @PreAuthorize("hasAuthority('product:update')")
    public AdminProductReviewResponse moderateReview(
            @PathVariable("id") UUID id,
            @Valid @RequestBody ModerateReviewRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return reviewService.moderateReview(id, request, acceptLanguage);
    }

    @DeleteMapping("/api/v1/admin/catalog/reviews/{id}")
    @PreAuthorize("hasAuthority('product:delete:soft')")
    public ResponseEntity<Void> deleteAdminReview(@PathVariable("id") UUID id) {
        reviewService.deleteAdminReview(id);
        return ResponseEntity.noContent().build();
    }

    private static AuthenticatedUser requireUser() {
        return AuthenticatedUser.current()
                .orElseThrow(() -> new DomainException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required"));
    }
}