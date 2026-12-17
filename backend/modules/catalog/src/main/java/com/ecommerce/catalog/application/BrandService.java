package com.ecommerce.catalog.application;

import com.ecommerce.catalog.api.CatalogHardDeleteHook;
import com.ecommerce.catalog.domain.entity.Brand;
import com.ecommerce.sharedsecurity.CurrentUserPasswordVerifier;
import org.springframework.beans.factory.ObjectProvider;
import com.ecommerce.catalog.infrastructure.persistence.BrandRepository;
import com.ecommerce.catalog.infrastructure.persistence.ProductRepository;
import com.ecommerce.catalog.web.dto.CatalogRequests.HardDeleteConfirmRequest;
import com.ecommerce.catalog.web.dto.CatalogRequests.SaveBrandRequest;
import com.ecommerce.catalog.web.dto.CatalogResponses.BrandResponse;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class BrandService {

    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;
    private final ObjectProvider<CurrentUserPasswordVerifier> passwordVerifierProvider;
    private final ObjectProvider<CatalogHardDeleteHook> hardDeleteHookProvider;

    @Autowired
    public BrandService(
            BrandRepository brandRepository,
            ProductRepository productRepository,
            ObjectProvider<CurrentUserPasswordVerifier> passwordVerifierProvider,
            ObjectProvider<CatalogHardDeleteHook> hardDeleteHookProvider
    ) {
        this.brandRepository = brandRepository;
        this.productRepository = productRepository;
        this.passwordVerifierProvider = passwordVerifierProvider;
        this.hardDeleteHookProvider = hardDeleteHookProvider;
    }

    public BrandService(BrandRepository brandRepository) {
        this(brandRepository, null, null, null);
    }

    public List<BrandResponse> listBrands(String locale, boolean activeOnly) {
        String resolvedLocale = CatalogService.normalizeLocale(locale);
        List<Brand> brands = activeOnly
                ? brandRepository.findAllByDeletedAtIsNullAndActiveTrueOrderBySortOrderAscIdAsc()
                : brandRepository.findAllByDeletedAtIsNullOrderBySortOrderAscIdAsc();
        return brands.stream().map(b -> toResponse(b, resolvedLocale)).toList();
    }

    public List<BrandResponse> listTrashedBrands(String locale) {
        String resolvedLocale = CatalogService.normalizeLocale(locale);
        return brandRepository.findAllByDeletedAtIsNotNullOrderByDeletedAtDescIdDesc().stream()
                .map(b -> toResponse(b, resolvedLocale))
                .toList();
    }

    public BrandResponse getById(Long id, String locale) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "BRAND_NOT_FOUND", "Brand not found"));
        return toResponse(brand, CatalogService.normalizeLocale(locale));
    }

    @Transactional
    public BrandResponse createBrand(SaveBrandRequest req, String locale) {
        String slug = req.slug().trim().toLowerCase(Locale.ROOT);
        if (brandRepository.existsBySlugIgnoreCase(slug)) {
            throw new DomainException(HttpStatus.CONFLICT, "BRAND_SLUG_ALREADY_EXISTS", "Brand slug already exists");
        }
        Brand brand = Brand.create(
                slug,
                req.nameAr(),
                req.nameEn(),
                req.descriptionAr(),
                req.descriptionEn(),
                req.logoUrl(),
                req.websiteUrl(),
                req.sortOrder(),
                req.active(),
                Instant.now()
        );
        return toResponse(brandRepository.save(brand), CatalogService.normalizeLocale(locale));
    }

    @Transactional
    public BrandResponse updateBrand(Long id, SaveBrandRequest req, String locale) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "BRAND_NOT_FOUND", "Brand not found"));
        if (brand.isDeleted()) {
            throw new DomainException(HttpStatus.CONFLICT, "BRAND_DELETED", "Restore brand before editing");
        }
        String slug = req.slug().trim().toLowerCase(Locale.ROOT);
        if (brandRepository.existsBySlugIgnoreCaseAndIdNot(slug, id)) {
            throw new DomainException(HttpStatus.CONFLICT, "BRAND_SLUG_ALREADY_EXISTS", "Brand slug already exists");
        }
        brand.update(
                slug,
                req.nameAr(),
                req.nameEn(),
                req.descriptionAr(),
                req.descriptionEn(),
                req.logoUrl(),
                req.websiteUrl(),
                req.sortOrder(),
                req.active(),
                Instant.now()
        );
        return toResponse(brandRepository.save(brand), CatalogService.normalizeLocale(locale));
    }

    @Transactional
    public BrandResponse updateBrandStatus(Long id, boolean active, String locale) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "BRAND_NOT_FOUND", "Brand not found"));
        if (brand.isDeleted()) {
            throw new DomainException(HttpStatus.CONFLICT, "BRAND_DELETED", "Restore brand before changing status");
        }
        brand.setActive(active, Instant.now());
        return toResponse(brandRepository.save(brand), CatalogService.normalizeLocale(locale));
    }

    @Transactional
    public void softDeleteBrand(Long id) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "BRAND_NOT_FOUND", "Brand not found"));
        if (productRepository != null) {
            long activeProducts = productRepository.countByBrandIdAndDeletedAtIsNull(id);
            if (activeProducts > 0) {
                throw new DomainException(
                        HttpStatus.CONFLICT,
                        "BRAND_NOT_EMPTY",
                        "Cannot move brand to trash while active products are assigned to it. Deactivate it instead.",
                        Map.of("brandId", id, "productCount", activeProducts)
                );
            }
        }
        if (!brand.isDeleted()) {
            brand.softDelete(Instant.now());
            brandRepository.save(brand);
        }
    }

    @Transactional
    public BrandResponse restoreBrand(Long id, String locale) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "BRAND_NOT_FOUND", "Brand not found"));
        if (brand.isDeleted()) {
            brand.restore(Instant.now());
            brand = brandRepository.save(brand);
        }
        return toResponse(brand, CatalogService.normalizeLocale(locale));
    }

    @Transactional
    public void hardDeleteBrand(Long id, HardDeleteConfirmRequest req) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "BRAND_NOT_FOUND", "Brand not found"));
        if (!brand.isDeleted()) {
            throw new DomainException(HttpStatus.CONFLICT, "ITEM_NOT_IN_TRASH", "Brand must be in trash before permanent deletion");
        }
        CurrentUserPasswordVerifier verifier = passwordVerifierProvider == null ? null : passwordVerifierProvider.getIfAvailable();
        if (verifier != null) {
            verifier.verifyCurrentUserPassword(req.confirmPassword());
        }
        if (productRepository != null) {
            long linked = productRepository.countByBrandId(id);
            if (linked > 0) {
                throw new DomainException(
                        HttpStatus.CONFLICT,
                        "BRAND_NOT_EMPTY",
                        "Cannot permanently delete brand while products still reference it (including Trash)",
                        Map.of("brandId", id, "productCount", linked)
                );
            }
        }
        String expected = req.confirmName().trim();
        boolean matches = brand.getNameAr().equalsIgnoreCase(expected)
                || (brand.getNameEn() != null && brand.getNameEn().equalsIgnoreCase(expected))
                || brand.getSlug().equalsIgnoreCase(expected);
        if (!matches) {
            throw new DomainException(
                    HttpStatus.BAD_REQUEST,
                    "VALIDATION_FAILED",
                    "Confirmation brand name does not match the target brand"
            );
        }
        String logoUrl = brand.getLogoUrl();
        String displayName = brand.getNameAr();
        brandRepository.delete(brand);
        CatalogHardDeleteHook hook = hardDeleteHookProvider == null ? null : hardDeleteHookProvider.getIfAvailable();
        if (hook != null) {
            hook.onHardDeleted("BRAND", String.valueOf(id), displayName, logoUrl);
        }
    }

    private BrandResponse toResponse(Brand brand, String locale) {
        return new BrandResponse(
                brand.getId(),
                brand.getSlug(),
                brand.resolveName(locale),
                brand.resolveDescription(locale),
                brand.getNameAr(),
                brand.getNameEn(),
                brand.getDescriptionAr(),
                brand.getDescriptionEn(),
                brand.getLogoUrl(),
                brand.getWebsiteUrl(),
                brand.getSortOrder(),
                brand.isActive(),
                brand.isDeleted(),
                brand.getDeletedAt(),
                brand.getCreatedAt(),
                brand.getUpdatedAt()
        );
    }
}