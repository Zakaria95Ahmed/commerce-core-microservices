package com.ecommerce.catalog.infrastructure.persistence;

import com.ecommerce.catalog.domain.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID> {

    @EntityGraph(attributePaths = {"translations", "category", "category.translations", "brand"})
    Optional<Product> findWithDetailsById(UUID id);

    @EntityGraph(attributePaths = {"translations", "category", "category.translations", "brand"})
    @Query("""
            SELECT p FROM Product p
            LEFT JOIN p.brand b
            WHERE p.slug = :slug
              AND p.deletedAt IS NULL
              AND p.active = true
              AND p.category.deletedAt IS NULL
              AND p.category.active = true
              AND (b IS NULL OR (b.deletedAt IS NULL AND b.active = true))
            """)
    Optional<Product> findWithDetailsBySlugAndDeletedAtIsNullAndActiveTrue(@Param("slug") String slug);

    @EntityGraph(attributePaths = {"translations", "category", "category.translations", "brand"})
    List<Product> findAllWithDetailsByIdIn(Collection<UUID> ids);

    @Query("""
            SELECT p.id FROM Product p
            LEFT JOIN p.brand b
            WHERE p.deletedAt IS NULL
              AND (:activeOnly = false
                   OR (p.active = true
                       AND p.category.active = true
                       AND p.category.deletedAt IS NULL
                       AND (b IS NULL OR (b.active = true AND b.deletedAt IS NULL))))
              AND (:categorySlug = '' OR p.category.slug = :categorySlug)
              AND (:onPromoOnly = false OR p.onPromo = true)
              AND (:q = '' OR LOWER(p.sku) LIKE CONCAT('%', :q, '%')
                   OR EXISTS (
                       SELECT 1 FROM ProductTranslation t
                       WHERE t.product = p AND LOWER(t.name) LIKE CONCAT('%', :q, '%')
                   ))
            ORDER BY p.createdAt DESC, p.id DESC
            """)
    Page<UUID> searchActiveProductIds(
            @Param("q") String q,
            @Param("categorySlug") String categorySlug,
            @Param("onPromoOnly") boolean onPromoOnly,
            @Param("activeOnly") boolean activeOnly,
            Pageable pageable
    );

    @Query("""
            SELECT p.id FROM Product p
            WHERE p.deletedAt IS NOT NULL
              AND (:q = '' OR LOWER(p.sku) LIKE CONCAT('%', :q, '%')
                   OR EXISTS (
                       SELECT 1 FROM ProductTranslation t
                       WHERE t.product = p AND LOWER(t.name) LIKE CONCAT('%', :q, '%')
                   ))
            ORDER BY p.deletedAt DESC, p.id DESC
            """)
    Page<UUID> searchTrashedProductIds(@Param("q") String q, Pageable pageable);

    @EntityGraph(attributePaths = {"translations", "category", "category.translations", "brand"})
    @Query("""
            SELECT p FROM Product p
            LEFT JOIN p.brand b
            WHERE p.flagBestDeal = true
              AND p.deletedAt IS NULL
              AND p.active = true
              AND p.category.deletedAt IS NULL
              AND p.category.active = true
              AND (b IS NULL OR (b.deletedAt IS NULL AND b.active = true))
            ORDER BY p.updatedAt DESC
            """)
    List<Product> findAllByFlagBestDealTrueAndDeletedAtIsNullAndActiveTrueOrderByUpdatedAtDesc();

    @EntityGraph(attributePaths = {"translations", "category", "category.translations", "brand"})
    @Query("""
            SELECT p FROM Product p
            LEFT JOIN p.brand b
            WHERE p.flagAdOne = true
              AND p.deletedAt IS NULL
              AND p.active = true
              AND p.category.deletedAt IS NULL
              AND p.category.active = true
              AND (b IS NULL OR (b.deletedAt IS NULL AND b.active = true))
            ORDER BY p.updatedAt DESC
            """)
    List<Product> findAllByFlagAdOneTrueAndDeletedAtIsNullAndActiveTrueOrderByUpdatedAtDesc();

    @EntityGraph(attributePaths = {"translations", "category", "category.translations", "brand"})
    @Query("""
            SELECT p FROM Product p
            LEFT JOIN p.brand b
            WHERE p.flagFeatured = true
              AND p.deletedAt IS NULL
              AND p.active = true
              AND p.category.deletedAt IS NULL
              AND p.category.active = true
              AND (b IS NULL OR (b.deletedAt IS NULL AND b.active = true))
            ORDER BY p.updatedAt DESC
            """)
    List<Product> findAllByFlagFeaturedTrueAndDeletedAtIsNullAndActiveTrueOrderByUpdatedAtDesc();

    @EntityGraph(attributePaths = {"translations", "category", "category.translations", "brand"})
    @Query("""
            SELECT p FROM Product p
            LEFT JOIN p.brand b
            WHERE p.flagTrending = true
              AND p.deletedAt IS NULL
              AND p.active = true
              AND p.category.deletedAt IS NULL
              AND p.category.active = true
              AND (b IS NULL OR (b.deletedAt IS NULL AND b.active = true))
            ORDER BY p.updatedAt DESC
            """)
    List<Product> findAllByFlagTrendingTrueAndDeletedAtIsNullAndActiveTrueOrderByUpdatedAtDesc();

    long countByFlagBestDealTrueAndDeletedAtIsNullAndIdNot(UUID excludeId);

    long countByFlagAdOneTrueAndDeletedAtIsNullAndIdNot(UUID excludeId);

    long countByFlagFeaturedTrueAndDeletedAtIsNullAndIdNot(UUID excludeId);

    long countByFlagTrendingTrueAndDeletedAtIsNullAndIdNot(UUID excludeId);

    boolean existsBySkuIgnoreCase(String sku);

    boolean existsBySlugIgnoreCase(String slug);

    long countByCategoryIdAndDeletedAtIsNull(Long categoryId);

    long countByCategoryId(Long categoryId);

    long countByBrandIdAndDeletedAtIsNull(Long brandId);

    long countByBrandId(Long brandId);
}