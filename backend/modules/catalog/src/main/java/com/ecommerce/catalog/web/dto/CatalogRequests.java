package com.ecommerce.catalog.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public final class CatalogRequests {

    private CatalogRequests() {
    }

    public record ProductMediaItemRequest(
            @NotBlank @Size(max = 500) String url,
            @Size(max = 20) String mediaKind,
            Integer sortOrder
    ) {
    }

    public record SaveCategoryRequest(
            @NotBlank @Size(max = 120) String slug,
            @NotBlank @Size(max = 160) String nameAr,
            String descriptionAr,
            @Size(max = 160) String nameEn,
            String descriptionEn,
            int sortOrder,
            boolean active
    ) {
    }

    public record UpdateActiveStatusRequest(
            boolean active
    ) {
    }

    public record HardDeleteConfirmRequest(
            @NotBlank(message = "Confirmation name is required")
            String confirmName,
            @NotBlank(message = "Current admin password is required")
            String confirmPassword
    ) {
        public HardDeleteConfirmRequest(String confirmName) {
            this(confirmName, null);
        }
    }

    public record SaveBrandRequest(
            @NotBlank @Size(max = 120) String slug,
            @NotBlank @Size(max = 160) String nameAr,
            @Size(max = 160) String nameEn,
            String descriptionAr,
            String descriptionEn,
            @Size(max = 500) String logoUrl,
            @Size(max = 500) String websiteUrl,
            int sortOrder,
            boolean active
    ) {
    }

    public record CreateProductRequest(
            @NotBlank @Size(max = 80) String sku,
            @NotBlank @Size(max = 160) String slug,
            @NotNull Long categoryId,
            @NotBlank @Size(max = 200) String nameAr,
            @Size(max = 500) String shortDescriptionAr,
            String descriptionAr,
            String specificationsAr,
            @Size(max = 200) String nameEn,
            @Size(max = 500) String shortDescriptionEn,
            String descriptionEn,
            String specificationsEn,
            @NotNull @DecimalMin("0.01") BigDecimal originalPrice,
            @DecimalMin("0.01") BigDecimal promoPrice,
            @NotBlank @Size(min = 3, max = 3) String currencyCode,
            @Min(0) int stockQuantity,
            @Size(max = 500) String primaryImageUrl,
            Long brandId,
            @Size(max = 20) List<@Valid ProductMediaItemRequest> mediaGallery
    ) {
        public CreateProductRequest(
                String sku, String slug, Long categoryId,
                String nameAr, String shortDescriptionAr, String descriptionAr, String specificationsAr,
                String nameEn, String shortDescriptionEn, String descriptionEn, String specificationsEn,
                BigDecimal originalPrice, BigDecimal promoPrice, String currencyCode,
                int stockQuantity, String primaryImageUrl, Long brandId
        ) {
            this(
                    sku, slug, categoryId, nameAr, shortDescriptionAr, descriptionAr, specificationsAr,
                    nameEn, shortDescriptionEn, descriptionEn, specificationsEn,
                    originalPrice, promoPrice, currencyCode, stockQuantity, primaryImageUrl, brandId, null
            );
        }

        public CreateProductRequest(
                String sku, String slug, Long categoryId,
                String nameAr, String shortDescriptionAr, String descriptionAr, String specificationsAr,
                String nameEn, String shortDescriptionEn, String descriptionEn, String specificationsEn,
                BigDecimal originalPrice, BigDecimal promoPrice, String currencyCode,
                int stockQuantity, String primaryImageUrl
        ) {
            this(
                    sku, slug, categoryId, nameAr, shortDescriptionAr, descriptionAr, specificationsAr,
                    nameEn, shortDescriptionEn, descriptionEn, specificationsEn,
                    originalPrice, promoPrice, currencyCode, stockQuantity, primaryImageUrl, null, null
            );
        }
    }

    public record UpdateProductRequest(
            @NotNull Long categoryId,
            @NotBlank @Size(max = 200) String nameAr,
            @Size(max = 500) String shortDescriptionAr,
            String descriptionAr,
            String specificationsAr,
            @Size(max = 200) String nameEn,
            @Size(max = 500) String shortDescriptionEn,
            String descriptionEn,
            String specificationsEn,
            @NotNull @DecimalMin("0.01") BigDecimal originalPrice,
            @DecimalMin("0.01") BigDecimal promoPrice,
            @NotBlank @Size(min = 3, max = 3) String currencyCode,
            @Min(0) int stockQuantity,
            @Size(max = 500) String primaryImageUrl,
            Long expectedVersion,
            Long brandId,
            @Size(max = 20) List<@Valid ProductMediaItemRequest> mediaGallery
    ) {
        public UpdateProductRequest(
                Long categoryId,
                String nameAr, String shortDescriptionAr, String descriptionAr, String specificationsAr,
                String nameEn, String shortDescriptionEn, String descriptionEn, String specificationsEn,
                BigDecimal originalPrice, BigDecimal promoPrice, String currencyCode,
                int stockQuantity, String primaryImageUrl, Long expectedVersion, Long brandId
        ) {
            this(
                    categoryId, nameAr, shortDescriptionAr, descriptionAr, specificationsAr,
                    nameEn, shortDescriptionEn, descriptionEn, specificationsEn,
                    originalPrice, promoPrice, currencyCode, stockQuantity, primaryImageUrl, expectedVersion, brandId, null
            );
        }

        public UpdateProductRequest(
                Long categoryId,
                String nameAr, String shortDescriptionAr, String descriptionAr, String specificationsAr,
                String nameEn, String shortDescriptionEn, String descriptionEn, String specificationsEn,
                BigDecimal originalPrice, BigDecimal promoPrice, String currencyCode,
                int stockQuantity, String primaryImageUrl, Long expectedVersion
        ) {
            this(
                    categoryId, nameAr, shortDescriptionAr, descriptionAr, specificationsAr,
                    nameEn, shortDescriptionEn, descriptionEn, specificationsEn,
                    originalPrice, promoPrice, currencyCode, stockQuantity, primaryImageUrl, expectedVersion, null, null
            );
        }
    }

    public record UpdateProductFlagsRequest(
            boolean bestDeal,
            boolean adOne,
            boolean featured,
            boolean trending
    ) {
    }

    public record HardDeleteProductRequest(
            @NotBlank(message = "Confirmation product name is required")
            String confirmProductName,
            @NotBlank(message = "Current admin password is required")
            String confirmPassword
    ) {
        public HardDeleteProductRequest(String confirmProductName) {
            this(confirmProductName, null);
        }
    }
}