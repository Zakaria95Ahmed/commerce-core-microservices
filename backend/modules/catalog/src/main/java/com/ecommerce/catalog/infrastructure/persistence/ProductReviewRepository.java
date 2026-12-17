package com.ecommerce.catalog.infrastructure.persistence;

import com.ecommerce.catalog.domain.entity.ProductReview;
import com.ecommerce.catalog.domain.model.ProductReviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductReviewRepository extends JpaRepository<ProductReview, UUID> {

    List<ProductReview> findAllByProductIdAndStatusOrderByCreatedAtDesc(UUID productId, ProductReviewStatus status);

    Optional<ProductReview> findByProductIdAndUserId(UUID productId, UUID userId);

    List<ProductReview> findAllByOrderByCreatedAtDesc();

    void deleteByProductIdAndUserId(UUID productId, UUID userId);
}