package com.ecommerce.catalog.web.dto;

import com.ecommerce.catalog.domain.model.ProductReviewStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ProductReviewDtos {

    private ProductReviewDtos() {
    }

    public record SubmitProductReviewRequest(
            @Min(1) @Max(5) int rating,
            @Size(max = 160) String title,
            @NotBlank @Size(min = 3, max = 2000) String comment
    ) {
    }

    public record ModerateReviewRequest(
            @NotNull ProductReviewStatus status,
            @Size(max = 2000) String adminReply
    ) {
    }

    public record ProductReviewItemResponse(
            UUID id,
            UUID productId,
            String authorName,
            int rating,
            String title,
            String comment,
            boolean verifiedPurchase,
            ProductReviewStatus status,
            String adminReply,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record ProductReviewsSummaryResponse(
            UUID productId,
            String productSlug,
            double averageRating,
            long totalReviews,
            Map<Integer, Long> ratingCounts,
            ProductReviewItemResponse myReview,
            List<ProductReviewItemResponse> items
    ) {
    }

    public record AdminProductReviewResponse(
            UUID id,
            UUID productId,
            String productSku,
            String productSlug,
            String productName,
            UUID userId,
            String authorName,
            int rating,
            String title,
            String comment,
            boolean verifiedPurchase,
            ProductReviewStatus status,
            String adminReply,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record AdminReviewsOverviewResponse(
            long totalCount,
            long approvedCount,
            long pendingCount,
            long hiddenCount,
            double averageRating,
            List<AdminProductReviewResponse> items
    ) {
    }
}