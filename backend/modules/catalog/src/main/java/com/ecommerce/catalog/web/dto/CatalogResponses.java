package com.ecommerce.catalog.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class CatalogResponses {

    private CatalogResponses() {
    }

    public record ProductMediaItemResponse(
            UUID id,
            String url,
            String mediaKind,
            int sortOrder
    ) {
    }

    public record CategoryResponse(
            Long id,
            String slug,
            String name,
            String description,
            String nameAr,
            String nameEn,
            String descriptionAr,
            String descriptionEn,
            int sortOrder,
            boolean active,
            boolean deleted,
            Instant deletedAt
    ) {
        public CategoryResponse(
                Long id, String slug, String name, String description,
                String nameAr, String nameEn, int sortOrder, boolean active
        ) {
            this(id, slug, name, description, nameAr, nameEn, description, null, sortOrder, active, false, null);
        }
    }

    public record BrandResponse(
            Long id,
            String slug,
            String name,
            String description,
            String nameAr,
            String nameEn,
            String descriptionAr,
            String descriptionEn,
            String logoUrl,
            String websiteUrl,
            int sortOrder,
            boolean active,
            boolean deleted,
            Instant deletedAt,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record ProductFlagsResponse(
            boolean bestDeal,
            boolean adOne,
            boolean featured,
            boolean trending
    ) {
    }

    public record ProductResponse(
            UUID id,
            String sku,
            String slug,
            Long categoryId,
            String categorySlug,
            String categoryName,
            String name,
            String shortDescription,
            String description,
            String specifications,
            String nameAr,
            String nameEn,
            String shortDescriptionAr,
            String shortDescriptionEn,
            String descriptionAr,
            String descriptionEn,
            String specificationsAr,
            String specificationsEn,
            BigDecimal originalPrice,
            BigDecimal promoPrice,
            BigDecimal effectivePrice,
            String currencyCode,
            boolean onPromo,
            boolean inStock,
            int stockQuantity,
            String primaryImageUrl,
            ProductFlagsResponse flags,
            boolean active,
            boolean deleted,
            Instant deletedAt,
            long version,
            Instant createdAt,
            Instant updatedAt,
            Long brandId,
            String brandSlug,
            String brandName,
            List<ProductMediaItemResponse> mediaGallery
    ) {
        public ProductResponse(
                UUID id, String sku, String slug, Long categoryId, String categorySlug, String categoryName,
                String name, String shortDescription, String description, String specifications,
                String nameAr, String nameEn, String shortDescriptionAr, String shortDescriptionEn,
                String descriptionAr, String descriptionEn, String specificationsAr, String specificationsEn,
                BigDecimal originalPrice, BigDecimal promoPrice, BigDecimal effectivePrice, String currencyCode,
                boolean onPromo, boolean inStock, int stockQuantity, String primaryImageUrl,
                ProductFlagsResponse flags, boolean active, boolean deleted, Instant deletedAt,
                long version, Instant createdAt, Instant updatedAt, Long brandId, String brandSlug, String brandName
        ) {
            this(
                    id, sku, slug, categoryId, categorySlug, categoryName,
                    name, shortDescription, description, specifications,
                    nameAr, nameEn, shortDescriptionAr, shortDescriptionEn,
                    descriptionAr, descriptionEn, specificationsAr, specificationsEn,
                    originalPrice, promoPrice, effectivePrice, currencyCode,
                    onPromo, inStock, stockQuantity, primaryImageUrl, flags,
                    active, deleted, deletedAt, version, createdAt, updatedAt,
                    brandId, brandSlug, brandName, List.of()
            );
        }

        public ProductResponse(
                UUID id, String sku, String slug, Long categoryId, String categorySlug, String categoryName,
                String name, String shortDescription, String description, String specifications,
                String nameAr, String nameEn, String shortDescriptionAr, String shortDescriptionEn,
                String descriptionAr, String descriptionEn, String specificationsAr, String specificationsEn,
                BigDecimal originalPrice, BigDecimal promoPrice, BigDecimal effectivePrice, String currencyCode,
                boolean onPromo, boolean inStock, int stockQuantity, String primaryImageUrl,
                ProductFlagsResponse flags, boolean active, boolean deleted, Instant deletedAt,
                long version, Instant createdAt, Instant updatedAt
        ) {
            this(
                    id, sku, slug, categoryId, categorySlug, categoryName,
                    name, shortDescription, description, specifications,
                    nameAr, nameEn, shortDescriptionAr, shortDescriptionEn,
                    descriptionAr, descriptionEn, specificationsAr, specificationsEn,
                    originalPrice, promoPrice, effectivePrice, currencyCode,
                    onPromo, inStock, stockQuantity, primaryImageUrl, flags,
                    active, deleted, deletedAt, version, createdAt, updatedAt,
                    null, null, null, List.of()
            );
        }
    }

    public record ProductPageResponse(
            List<ProductResponse> items,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {
    }

    public record HomepageCatalogResponse(
            ProductResponse bestDeal,
            ProductResponse adOne,
            List<ProductResponse> featured,
            List<ProductResponse> trending,
            List<CategoryResponse> categories
    ) {
    }
}