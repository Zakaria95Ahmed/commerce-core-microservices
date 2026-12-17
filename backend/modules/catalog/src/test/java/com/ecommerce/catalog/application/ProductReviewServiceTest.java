package com.ecommerce.catalog.application;

import com.ecommerce.catalog.api.ProductPurchaseVerificationPort;
import com.ecommerce.catalog.domain.entity.Category;
import com.ecommerce.catalog.domain.entity.Product;
import com.ecommerce.catalog.domain.entity.ProductReview;
import com.ecommerce.catalog.domain.model.ProductReviewStatus;
import com.ecommerce.catalog.infrastructure.persistence.ProductRepository;
import com.ecommerce.catalog.infrastructure.persistence.ProductReviewRepository;
import com.ecommerce.catalog.web.dto.ProductReviewDtos.AdminProductReviewResponse;
import com.ecommerce.catalog.web.dto.ProductReviewDtos.ModerateReviewRequest;
import com.ecommerce.catalog.web.dto.ProductReviewDtos.ProductReviewItemResponse;
import com.ecommerce.catalog.web.dto.ProductReviewDtos.ProductReviewsSummaryResponse;
import com.ecommerce.catalog.web.dto.ProductReviewDtos.SubmitProductReviewRequest;
import com.ecommerce.sharedkernel.money.Money;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProductReviewServiceTest {

    @SuppressWarnings("unchecked")
    @Test
    void shouldSubmitVerifiedPurchaseReviewAndComputeRatingSummary() {
        ProductRepository prodRepo = mock(ProductRepository.class);
        ProductReviewRepository reviewRepo = mock(ProductReviewRepository.class);
        ProductPurchaseVerificationPort verifier = mock(ProductPurchaseVerificationPort.class);
        ObjectProvider<ProductPurchaseVerificationPort> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(verifier);

        Category cat = Category.create("smart-watches", "ساعات ذكية", null, "Smart Watches", null, 1, Instant.now());
        Product product = Product.create(
                "SW-900", "smart-watch-900", cat,
                "ساعة ذكية برو", null, null, null,
                Money.of(new BigDecimal("1500.00"), "EGP"), null, 10, null, Instant.now()
        );

        UUID userId = UUID.randomUUID();
        AuthenticatedUser user = new AuthenticatedUser(userId, "cust1", "أحمد محمود", Set.of("CUSTOMER"), Set.of());

        when(prodRepo.findWithDetailsBySlugAndDeletedAtIsNullAndActiveTrue("smart-watch-900"))
                .thenReturn(Optional.of(product));
        when(verifier.hasVerifiedPurchase(userId, product.getId())).thenReturn(true);
        when(reviewRepo.findByProductIdAndUserId(product.getId(), userId)).thenReturn(Optional.empty());
        when(reviewRepo.save(any(ProductReview.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductReviewService service = new ProductReviewService(prodRepo, reviewRepo, provider);
        ProductReviewItemResponse created = service.submitCustomerReview(
                "smart-watch-900",
                new SubmitProductReviewRequest(5, "ممتازة جدًا", "بطارية تدوم طويلًا وشاشة واضحة"),
                user
        );

        assertThat(created.verifiedPurchase()).isTrue();
        assertThat(created.rating()).isEqualTo(5);
        assertThat(created.authorName()).isEqualTo("cust1");

        ProductReview r1 = ProductReview.create(product.getId(), userId, "أحمد محمود", 5, "ممتازة", "رائعة", true, Instant.now());
        ProductReview r2 = ProductReview.create(product.getId(), UUID.randomUUID(), "سارة علي", 4, "جيدة", "توصيل سريع", false, Instant.now());
        when(reviewRepo.findAllByProductIdAndStatusOrderByCreatedAtDesc(product.getId(), ProductReviewStatus.APPROVED))
                .thenReturn(List.of(r1, r2));

        ProductReviewsSummaryResponse summary = service.getPublicReviews("smart-watch-900", user);
        assertThat(summary.totalReviews()).isEqualTo(2);
        assertThat(summary.averageRating()).isEqualTo(4.5);
        assertThat(summary.ratingCounts().get(5)).isEqualTo(1L);
        assertThat(summary.ratingCounts().get(4)).isEqualTo(1L);

        when(reviewRepo.findById(r1.getId())).thenReturn(Optional.of(r1));
        when(prodRepo.findWithDetailsById(product.getId())).thenReturn(Optional.of(product));
        AdminProductReviewResponse moderated = service.moderateReview(
                r1.getId(),
                new ModerateReviewRequest(ProductReviewStatus.APPROVED, "شكرًا لتقييمك المميز!"),
                "ar"
        );
        assertThat(moderated.adminReply()).isEqualTo("شكرًا لتقييمك المميز!");
        assertThat(moderated.productName()).isEqualTo("ساعة ذكية برو");
    }
}