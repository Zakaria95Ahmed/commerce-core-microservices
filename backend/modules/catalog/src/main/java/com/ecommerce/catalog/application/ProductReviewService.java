package com.ecommerce.catalog.application;

import com.ecommerce.catalog.api.ProductPurchaseVerificationPort;
import com.ecommerce.catalog.domain.entity.Product;
import com.ecommerce.catalog.domain.entity.ProductReview;
import com.ecommerce.catalog.domain.model.ProductReviewStatus;
import com.ecommerce.catalog.infrastructure.persistence.ProductRepository;
import com.ecommerce.catalog.infrastructure.persistence.ProductReviewRepository;
import com.ecommerce.catalog.web.dto.ProductReviewDtos.AdminProductReviewResponse;
import com.ecommerce.catalog.web.dto.ProductReviewDtos.AdminReviewsOverviewResponse;
import com.ecommerce.catalog.web.dto.ProductReviewDtos.ModerateReviewRequest;
import com.ecommerce.catalog.web.dto.ProductReviewDtos.ProductReviewItemResponse;
import com.ecommerce.catalog.web.dto.ProductReviewDtos.ProductReviewsSummaryResponse;
import com.ecommerce.catalog.web.dto.ProductReviewDtos.SubmitProductReviewRequest;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ProductReviewService {

    private final ProductRepository productRepository;
    private final ProductReviewRepository reviewRepository;
    private final ObjectProvider<ProductPurchaseVerificationPort> purchaseVerificationProvider;

    public ProductReviewService(
            ProductRepository productRepository,
            ProductReviewRepository reviewRepository,
            ObjectProvider<ProductPurchaseVerificationPort> purchaseVerificationProvider
    ) {
        this.productRepository = productRepository;
        this.reviewRepository = reviewRepository;
        this.purchaseVerificationProvider = purchaseVerificationProvider;
    }

    public ProductReviewsSummaryResponse getPublicReviews(String slug, AuthenticatedUser currentUser) {
        Product product = requireActiveProduct(slug);
        List<ProductReview> approved = reviewRepository.findAllByProductIdAndStatusOrderByCreatedAtDesc(
                product.getId(), ProductReviewStatus.APPROVED
        );

        Map<Integer, Long> counts = new LinkedHashMap<>();
        for (int star = 5; star >= 1; star--) {
            counts.put(star, 0L);
        }
        long sum = 0L;
        for (ProductReview r : approved) {
            counts.merge(r.getRating(), 1L, Long::sum);
            sum += r.getRating();
        }
        double average = approved.isEmpty() ? 0.0 : Math.round((sum * 10.0) / approved.size()) / 10.0;

        ProductReviewItemResponse myReview = null;
        if (currentUser != null) {
            myReview = reviewRepository.findByProductIdAndUserId(product.getId(), currentUser.userId())
                    .map(ProductReviewService::toPublicItem)
                    .orElse(null);
        }

        List<ProductReviewItemResponse> items = approved.stream()
                .map(ProductReviewService::toPublicItem)
                .toList();

        return new ProductReviewsSummaryResponse(
                product.getId(),
                product.getSlug(),
                average,
                approved.size(),
                counts,
                myReview,
                items
        );
    }

    @Transactional
    public ProductReviewItemResponse submitCustomerReview(
            String slug,
            SubmitProductReviewRequest req,
            AuthenticatedUser user
    ) {
        Product product = requireActiveProduct(slug);
        ProductPurchaseVerificationPort verifier = purchaseVerificationProvider == null
                ? null
                : purchaseVerificationProvider.getIfAvailable();
        boolean verified = verifier != null && verifier.hasVerifiedPurchase(user.userId(), product.getId());

        String authorName = (user.username() != null && !user.username().isBlank())
                ? user.username().trim()
                : "Customer";
        Instant now = Instant.now();

        ProductReview review = reviewRepository.findByProductIdAndUserId(product.getId(), user.userId())
                .map(existing -> {
                    existing.updateCustomerSubmission(authorName, req.rating(), req.title(), req.comment(), verified, now);
                    return existing;
                })
                .orElseGet(() -> ProductReview.create(
                        product.getId(),
                        user.userId(),
                        authorName,
                        req.rating(),
                        req.title(),
                        req.comment(),
                        verified,
                        now
                ));

        ProductReview saved = reviewRepository.save(review);
        return toPublicItem(saved);
    }

    @Transactional
    public void deleteMyReview(String slug, AuthenticatedUser user) {
        Product product = requireActiveProduct(slug);
        reviewRepository.deleteByProductIdAndUserId(product.getId(), user.userId());
    }

    public AdminReviewsOverviewResponse listAdminReviews(
            String q,
            ProductReviewStatus statusFilter,
            String acceptLanguage
    ) {
        String locale = CatalogService.normalizeLocale(acceptLanguage);
        List<ProductReview> all = reviewRepository.findAllByOrderByCreatedAtDesc();

        long approvedCount = all.stream().filter(r -> r.getStatus() == ProductReviewStatus.APPROVED).count();
        long pendingCount = all.stream().filter(r -> r.getStatus() == ProductReviewStatus.PENDING).count();
        long hiddenCount = all.stream().filter(r -> r.getStatus() == ProductReviewStatus.HIDDEN).count();
        double average = all.isEmpty()
                ? 0.0
                : Math.round((all.stream().mapToInt(ProductReview::getRating).sum() * 10.0) / all.size()) / 10.0;

        Set<UUID> productIds = all.stream().map(ProductReview::getProductId).collect(Collectors.toSet());
        Map<UUID, Product> productsById = productIds.isEmpty()
                ? Map.of()
                : productRepository.findAllWithDetailsByIdIn(productIds).stream()
                        .collect(Collectors.toMap(Product::getId, Function.identity()));

        String normalizedQ = (q == null || q.isBlank()) ? "" : q.trim().toLowerCase(Locale.ROOT);

        List<AdminProductReviewResponse> filtered = all.stream()
                .filter(r -> statusFilter == null || r.getStatus() == statusFilter)
                .map(r -> toAdminItem(r, productsById.get(r.getProductId()), locale))
                .filter(item -> matchesSearch(item, normalizedQ))
                .toList();

        return new AdminReviewsOverviewResponse(
                all.size(),
                approvedCount,
                pendingCount,
                hiddenCount,
                average,
                filtered
        );
    }

    @Transactional
    public AdminProductReviewResponse moderateReview(
            UUID reviewId,
            ModerateReviewRequest req,
            String acceptLanguage
    ) {
        ProductReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "REVIEW_NOT_FOUND", "Review not found"));
        review.moderate(req.status(), req.adminReply(), Instant.now());
        ProductReview saved = reviewRepository.save(review);
        Product product = productRepository.findWithDetailsById(saved.getProductId()).orElse(null);
        return toAdminItem(saved, product, CatalogService.normalizeLocale(acceptLanguage));
    }

    @Transactional
    public void deleteAdminReview(UUID reviewId) {
        if (!reviewRepository.existsById(reviewId)) {
            throw new DomainException(HttpStatus.NOT_FOUND, "REVIEW_NOT_FOUND", "Review not found");
        }
        reviewRepository.deleteById(reviewId);
    }

    private Product requireActiveProduct(String slug) {
        return productRepository.findWithDetailsBySlugAndDeletedAtIsNullAndActiveTrue(slug.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Product not found"));
    }

    private static boolean matchesSearch(AdminProductReviewResponse item, String q) {
        if (q.isEmpty()) return true;
        return containsIgnoreCase(item.authorName(), q)
                || containsIgnoreCase(item.productName(), q)
                || containsIgnoreCase(item.productSku(), q)
                || containsIgnoreCase(item.title(), q)
                || containsIgnoreCase(item.comment(), q);
    }

    private static boolean containsIgnoreCase(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    private static ProductReviewItemResponse toPublicItem(ProductReview r) {
        return new ProductReviewItemResponse(
                r.getId(),
                r.getProductId(),
                r.getAuthorName(),
                r.getRating(),
                r.getTitle(),
                r.getComment(),
                r.isVerifiedPurchase(),
                r.getStatus(),
                r.getAdminReply(),
                r.getCreatedAt(),
                r.getUpdatedAt()
        );
    }

    private static AdminProductReviewResponse toAdminItem(ProductReview r, Product product, String locale) {
        String sku = product != null ? product.getSku() : "";
        String slug = product != null ? product.getSlug() : "";
        String name = product != null ? product.resolveTranslation(locale).getName() : "";
        return new AdminProductReviewResponse(
                r.getId(),
                r.getProductId(),
                sku,
                slug,
                name,
                r.getUserId(),
                r.getAuthorName(),
                r.getRating(),
                r.getTitle(),
                r.getComment(),
                r.isVerifiedPurchase(),
                r.getStatus(),
                r.getAdminReply(),
                r.getCreatedAt(),
                r.getUpdatedAt()
        );
    }
}