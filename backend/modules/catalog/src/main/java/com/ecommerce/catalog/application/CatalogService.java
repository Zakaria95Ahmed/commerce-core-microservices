package com.ecommerce.catalog.application;

import com.ecommerce.catalog.api.CatalogHardDeleteHook;
import com.ecommerce.catalog.domain.entity.Brand;
import com.ecommerce.catalog.domain.entity.Category;
import com.ecommerce.catalog.domain.entity.CategoryTranslation;
import com.ecommerce.catalog.domain.entity.Product;
import com.ecommerce.catalog.domain.entity.ProductMedia;
import com.ecommerce.catalog.domain.entity.ProductTranslation;
import com.ecommerce.catalog.domain.model.ProductFlagType;
import com.ecommerce.catalog.infrastructure.persistence.BrandRepository;
import com.ecommerce.catalog.infrastructure.persistence.CategoryRepository;
import com.ecommerce.catalog.infrastructure.persistence.ProductMediaRepository;
import com.ecommerce.catalog.infrastructure.persistence.ProductRepository;
import com.ecommerce.catalog.web.dto.CatalogRequests.CreateProductRequest;
import com.ecommerce.catalog.web.dto.CatalogRequests.HardDeleteConfirmRequest;
import com.ecommerce.catalog.web.dto.CatalogRequests.HardDeleteProductRequest;
import com.ecommerce.catalog.web.dto.CatalogRequests.ProductMediaItemRequest;
import com.ecommerce.catalog.web.dto.CatalogRequests.SaveCategoryRequest;
import com.ecommerce.catalog.web.dto.CatalogRequests.UpdateProductFlagsRequest;
import com.ecommerce.catalog.web.dto.CatalogRequests.UpdateProductRequest;
import com.ecommerce.catalog.web.dto.CatalogResponses.CategoryResponse;
import com.ecommerce.catalog.web.dto.CatalogResponses.HomepageCatalogResponse;
import com.ecommerce.catalog.web.dto.CatalogResponses.ProductFlagsResponse;
import com.ecommerce.catalog.web.dto.CatalogResponses.ProductMediaItemResponse;
import com.ecommerce.catalog.web.dto.CatalogResponses.ProductPageResponse;
import com.ecommerce.catalog.web.dto.CatalogResponses.ProductResponse;
import com.ecommerce.sharedkernel.money.Money;
import com.ecommerce.sharedsecurity.CurrentUserPasswordVerifier;
import com.ecommerce.sharedweb.error.DomainException;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class CatalogService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final BrandRepository brandRepository;
    private final ObjectProvider<CurrentUserPasswordVerifier> passwordVerifierProvider;
    private final ObjectProvider<CatalogHardDeleteHook> hardDeleteHookProvider;
    private final ObjectProvider<ProductMediaRepository> productMediaRepositoryProvider;
    private final ProductMediaMapper productMediaMapper;

    @Autowired
    public CatalogService(
            CategoryRepository categoryRepository,
            ProductRepository productRepository,
            BrandRepository brandRepository,
            ObjectProvider<CurrentUserPasswordVerifier> passwordVerifierProvider,
            ObjectProvider<CatalogHardDeleteHook> hardDeleteHookProvider,
            ObjectProvider<ProductMediaRepository> productMediaRepositoryProvider,
            ObjectProvider<ProductMediaMapper> productMediaMapperProvider
    ) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.brandRepository = brandRepository;
        this.passwordVerifierProvider = passwordVerifierProvider;
        this.hardDeleteHookProvider = hardDeleteHookProvider;
        this.productMediaRepositoryProvider = productMediaRepositoryProvider;
        ProductMediaMapper injected = productMediaMapperProvider == null ? null : productMediaMapperProvider.getIfAvailable();
        this.productMediaMapper = injected != null ? injected : Mappers.getMapper(ProductMediaMapper.class);
    }

    public CatalogService(
            CategoryRepository categoryRepository,
            ProductRepository productRepository,
            BrandRepository brandRepository,
            ObjectProvider<CurrentUserPasswordVerifier> passwordVerifierProvider,
            ObjectProvider<CatalogHardDeleteHook> hardDeleteHookProvider,
            ObjectProvider<ProductMediaRepository> productMediaRepositoryProvider
    ) {
        this(categoryRepository, productRepository, brandRepository, passwordVerifierProvider, hardDeleteHookProvider, productMediaRepositoryProvider, null);
    }

    public CatalogService(
            CategoryRepository categoryRepository,
            ProductRepository productRepository,
            BrandRepository brandRepository,
            ObjectProvider<CurrentUserPasswordVerifier> passwordVerifierProvider,
            ObjectProvider<CatalogHardDeleteHook> hardDeleteHookProvider
    ) {
        this(categoryRepository, productRepository, brandRepository, passwordVerifierProvider, hardDeleteHookProvider, null);
    }

    public CatalogService(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this(categoryRepository, productRepository, null, null, null, null);
    }

    public List<CategoryResponse> listCategories(String locale, boolean activeOnly) {
        String resolvedLocale = normalizeLocale(locale);
        List<Category> categories = activeOnly
                ? categoryRepository.findAllByDeletedAtIsNullAndActiveTrueOrderBySortOrderAscIdAsc()
                : categoryRepository.findAllByDeletedAtIsNullOrderBySortOrderAscIdAsc();
        return categories.stream()
                .map(c -> toCategoryResponse(c, resolvedLocale))
                .toList();
    }

    public List<CategoryResponse> listTrashedCategories(String locale) {
        String resolvedLocale = normalizeLocale(locale);
        return categoryRepository.findAllByDeletedAtIsNotNullOrderByDeletedAtDescIdDesc().stream()
                .map(c -> toCategoryResponse(c, resolvedLocale))
                .toList();
    }

    public CategoryResponse getAdminCategoryById(Long id, String locale) {
        Category category = categoryRepository.findWithTranslationsById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", "Category not found"));
        return toCategoryResponse(category, normalizeLocale(locale));
    }

    @Transactional
    public CategoryResponse createCategory(SaveCategoryRequest req, String locale) {
        String slug = req.slug().trim().toLowerCase(Locale.ROOT);
        if (categoryRepository.existsBySlugIgnoreCase(slug)) {
            throw new DomainException(HttpStatus.CONFLICT, "CATEGORY_SLUG_ALREADY_EXISTS", "Category slug already exists");
        }
        Instant now = Instant.now();
        Category category = Category.create(
                slug, req.nameAr(), req.descriptionAr(), req.nameEn(), req.descriptionEn(), req.sortOrder(), now
        );
        if (!req.active()) {
            category.updateDetails(slug, req.sortOrder(), false, now);
        }
        Category saved = categoryRepository.save(category);
        return toCategoryResponse(saved, normalizeLocale(locale));
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, SaveCategoryRequest req, String locale) {
        Category category = categoryRepository.findWithTranslationsById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", "Category not found"));
        if (category.isDeleted()) {
            throw new DomainException(HttpStatus.CONFLICT, "CATEGORY_DELETED", "Restore category before editing");
        }
        String slug = req.slug().trim().toLowerCase(Locale.ROOT);
        if (categoryRepository.existsBySlugIgnoreCaseAndIdNot(slug, id)) {
            throw new DomainException(HttpStatus.CONFLICT, "CATEGORY_SLUG_ALREADY_EXISTS", "Category slug already exists");
        }
        Instant now = Instant.now();
        category.updateDetails(slug, req.sortOrder(), req.active(), now);
        category.upsertTranslation("ar", req.nameAr(), req.descriptionAr());
        if (req.nameEn() != null && !req.nameEn().isBlank()) {
            category.upsertTranslation("en", req.nameEn(), req.descriptionEn());
        } else {
            category.removeTranslation("en");
        }
        Category saved = categoryRepository.save(category);
        return toCategoryResponse(saved, normalizeLocale(locale));
    }

    @Transactional
    public CategoryResponse updateCategoryStatus(Long id, boolean active, String locale) {
        Category category = categoryRepository.findWithTranslationsById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", "Category not found"));
        if (category.isDeleted()) {
            throw new DomainException(HttpStatus.CONFLICT, "CATEGORY_DELETED", "Restore category before changing status");
        }
        category.setActive(active, Instant.now());
        Category saved = categoryRepository.save(category);
        return toCategoryResponse(saved, normalizeLocale(locale));
    }

    @Transactional
    public void softDeleteCategory(Long id) {
        Category category = categoryRepository.findWithTranslationsById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", "Category not found"));
        long activeProducts = productRepository.countByCategoryIdAndDeletedAtIsNull(id);
        if (activeProducts > 0) {
            throw new DomainException(
                    HttpStatus.CONFLICT,
                    "CATEGORY_NOT_EMPTY",
                    "Cannot move category to trash while active products are assigned to it",
                    Map.of("categoryId", id, "productCount", activeProducts)
            );
        }
        if (!category.isDeleted()) {
            category.softDelete(Instant.now());
            categoryRepository.save(category);
        }
    }

    @Transactional
    public CategoryResponse restoreCategory(Long id, String locale) {
        Category category = categoryRepository.findWithTranslationsById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", "Category not found"));
        if (category.isDeleted()) {
            category.restore(Instant.now());
            category = categoryRepository.save(category);
        }
        return toCategoryResponse(category, normalizeLocale(locale));
    }

    @Transactional
    public void hardDeleteCategory(Long id, HardDeleteConfirmRequest req) {
        Category category = categoryRepository.findWithTranslationsById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", "Category not found"));
        if (!category.isDeleted()) {
            throw new DomainException(HttpStatus.CONFLICT, "ITEM_NOT_IN_TRASH", "Category must be in trash before permanent deletion (CATEGORY_NOT_IN_TRASH)");
        }
        verifyPasswordIfConfigured(req.confirmPassword());
        long linkedProducts = productRepository.countByCategoryId(id);
        if (linkedProducts > 0) {
            throw new DomainException(
                    HttpStatus.CONFLICT,
                    "CATEGORY_NOT_EMPTY",
                    "Cannot permanently delete category while products still reference it (including Trash)",
                    Map.of("categoryId", id, "productCount", linkedProducts)
            );
        }
        String expected = req.confirmName().trim();
        boolean matches = category.getTranslations().stream()
                .anyMatch(t -> t.getName().equalsIgnoreCase(expected))
                || category.getSlug().equalsIgnoreCase(expected);
        if (!matches) {
            throw new DomainException(
                    HttpStatus.BAD_REQUEST,
                    "VALIDATION_FAILED",
                    "Confirmation category name does not match the target category"
            );
        }
        String displayName = category.resolveTranslation("ar").getName();
        categoryRepository.delete(category);
        notifyHardDeleteHook("CATEGORY", String.valueOf(id), displayName, null);
    }

    public HomepageCatalogResponse getHomepageCatalog(String locale) {
        String resolvedLocale = normalizeLocale(locale);

        ProductResponse bestDeal = productRepository
                .findAllByFlagBestDealTrueAndDeletedAtIsNullAndActiveTrueOrderByUpdatedAtDesc()
                .stream()
                .findFirst()
                .map(p -> toProductResponse(p, resolvedLocale, loadMediaForProduct(p.getId())))
                .orElse(null);

        ProductResponse adOne = productRepository
                .findAllByFlagAdOneTrueAndDeletedAtIsNullAndActiveTrueOrderByUpdatedAtDesc()
                .stream()
                .findFirst()
                .map(p -> toProductResponse(p, resolvedLocale, loadMediaForProduct(p.getId())))
                .orElse(null);

        List<Product> featuredEntities = productRepository
                .findAllByFlagFeaturedTrueAndDeletedAtIsNullAndActiveTrueOrderByUpdatedAtDesc()
                .stream()
                .limit(ProductFlagType.FEATURED.maxAllowed())
                .toList();
        Map<UUID, List<ProductMediaItemResponse>> featuredMedia = loadMediaByProductIds(
                featuredEntities.stream().map(Product::getId).toList()
        );
        List<ProductResponse> featured = featuredEntities.stream()
                .map(p -> toProductResponse(p, resolvedLocale, featuredMedia.getOrDefault(p.getId(), List.of())))
                .toList();

        List<Product> trendingEntities = productRepository
                .findAllByFlagTrendingTrueAndDeletedAtIsNullAndActiveTrueOrderByUpdatedAtDesc()
                .stream()
                .limit(ProductFlagType.TRENDING.maxAllowed())
                .toList();
        Map<UUID, List<ProductMediaItemResponse>> trendingMedia = loadMediaByProductIds(
                trendingEntities.stream().map(Product::getId).toList()
        );
        List<ProductResponse> trending = trendingEntities.stream()
                .map(p -> toProductResponse(p, resolvedLocale, trendingMedia.getOrDefault(p.getId(), List.of())))
                .toList();

        List<CategoryResponse> categories = listCategories(resolvedLocale, true);
        return new HomepageCatalogResponse(bestDeal, adOne, featured, trending, categories);
    }

    public ProductPageResponse searchProducts(
            String q,
            String categorySlug,
            boolean onPromoOnly,
            boolean activeOnly,
            int page,
            int size,
            String locale
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String normalizedQ = (q == null || q.isBlank()) ? "" : q.trim().toLowerCase(Locale.ROOT);
        String normalizedCat = (categorySlug == null || categorySlug.isBlank()) ? "" : categorySlug.trim().toLowerCase(Locale.ROOT);
        String resolvedLocale = normalizeLocale(locale);

        Page<UUID> idPage = productRepository.searchActiveProductIds(
                normalizedQ, normalizedCat, onPromoOnly, activeOnly, PageRequest.of(safePage, safeSize)
        );

        List<ProductResponse> items = hydrateProductsInOrder(idPage.getContent(), resolvedLocale);
        return new ProductPageResponse(items, idPage.getNumber(), idPage.getSize(), idPage.getTotalElements(), idPage.getTotalPages());
    }

    public ProductPageResponse listTrashedProducts(String q, int page, int size, String locale) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String normalizedQ = (q == null || q.isBlank()) ? "" : q.trim().toLowerCase(Locale.ROOT);
        String resolvedLocale = normalizeLocale(locale);

        Page<UUID> idPage = productRepository.searchTrashedProductIds(normalizedQ, PageRequest.of(safePage, safeSize));
        List<ProductResponse> items = hydrateProductsInOrder(idPage.getContent(), resolvedLocale);
        return new ProductPageResponse(items, idPage.getNumber(), idPage.getSize(), idPage.getTotalElements(), idPage.getTotalPages());
    }

    public ProductResponse getPublicProductBySlug(String slug, String locale) {
        Product product = productRepository.findWithDetailsBySlugAndDeletedAtIsNullAndActiveTrue(slug.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Product not found"));
        return toProductResponse(product, normalizeLocale(locale), loadMediaForProduct(product.getId()));
    }

    public ProductResponse getAdminProductById(UUID productId, String locale) {
        Product product = productRepository.findWithDetailsById(productId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Product not found"));
        return toProductResponse(product, normalizeLocale(locale), loadMediaForProduct(product.getId()));
    }

    @Transactional
    public ProductResponse createProduct(CreateProductRequest req, String locale) {
        String sku = req.sku().trim().toUpperCase(Locale.ROOT);
        String slug = req.slug().trim().toLowerCase(Locale.ROOT);

        if (productRepository.existsBySkuIgnoreCase(sku)) {
            throw new DomainException(HttpStatus.CONFLICT, "SKU_ALREADY_EXISTS", "Product SKU already exists");
        }
        if (productRepository.existsBySlugIgnoreCase(slug)) {
            throw new DomainException(HttpStatus.CONFLICT, "SLUG_ALREADY_EXISTS", "Product slug already exists");
        }

        Category category = categoryRepository.findWithTranslationsById(req.categoryId())
                .filter(c -> c.getDeletedAt() == null)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", "Category not found"));

        Money originalMoney = Money.of(req.originalPrice(), req.currencyCode());
        Money promoMoney = req.promoPrice() == null ? null : Money.of(req.promoPrice(), req.currencyCode());
        String resolvedPrimary = resolvePrimaryImage(req.primaryImageUrl(), req.mediaGallery());

        Instant now = Instant.now();
        Product product = Product.create(
                sku, slug, category,
                req.nameAr(), req.shortDescriptionAr(), req.descriptionAr(), req.specificationsAr(),
                originalMoney, promoMoney, req.stockQuantity(), resolvedPrimary, now
        );

        if (req.nameEn() != null && !req.nameEn().isBlank()) {
            product.upsertTranslation("en", req.nameEn(), req.shortDescriptionEn(), req.descriptionEn(), req.specificationsEn());
        }
        Brand resolvedBrand = resolveBrandOrNull(req.brandId());
        if (resolvedBrand != null) {
            product.changeBrand(resolvedBrand, now);
        }

        Product saved = productRepository.save(product);
        List<ProductMediaItemResponse> gallery = replaceMediaGalleryIfProvided(saved.getId(), req.mediaGallery(), now);
        return toProductResponse(saved, normalizeLocale(locale), gallery);
    }

    @Transactional
    public ProductResponse updateProduct(UUID productId, UpdateProductRequest req, String locale) {
        Product product = productRepository.findWithDetailsById(productId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Product not found"));

        if (product.isDeleted()) {
            throw new DomainException(HttpStatus.CONFLICT, "PRODUCT_DELETED", "Restore product before editing");
        }
        if (req.expectedVersion() != null && !Objects.equals(req.expectedVersion(), product.getVersion())) {
            throw new DomainException(
                    HttpStatus.CONFLICT,
                    "OPTIMISTIC_LOCK_CONFLICT",
                    "Product was modified by another user. Refresh and retry."
            );
        }

        Category category = categoryRepository.findWithTranslationsById(req.categoryId())
                .filter(c -> c.getDeletedAt() == null)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", "Category not found"));

        Instant now = Instant.now();
        product.changeCategory(category, now);
        product.changeBrand(resolveBrandOrNull(req.brandId()), now);
        product.upsertTranslation("ar", req.nameAr(), req.shortDescriptionAr(), req.descriptionAr(), req.specificationsAr());
        if (req.nameEn() != null && !req.nameEn().isBlank()) {
            product.upsertTranslation("en", req.nameEn(), req.shortDescriptionEn(), req.descriptionEn(), req.specificationsEn());
        }
        Money originalMoney = Money.of(req.originalPrice(), req.currencyCode());
        Money promoMoney = req.promoPrice() == null ? null : Money.of(req.promoPrice(), req.currencyCode());
        product.updatePricing(originalMoney, promoMoney, now);
        product.updateStockQuantity(req.stockQuantity(), now);
        product.changePrimaryImage(resolvePrimaryImage(req.primaryImageUrl(), req.mediaGallery()), now);

        Product saved = productRepository.save(product);
        List<ProductMediaItemResponse> gallery = req.mediaGallery() != null
                ? replaceMediaGalleryIfProvided(saved.getId(), req.mediaGallery(), now)
                : loadMediaForProduct(saved.getId());
        return toProductResponse(saved, normalizeLocale(locale), gallery);
    }

    @Transactional
    public ProductResponse updateProductFlags(UUID productId, UpdateProductFlagsRequest req, String locale) {
        Product product = productRepository.findWithDetailsById(productId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Product not found"));

        if (product.isDeleted()) {
            throw new DomainException(HttpStatus.CONFLICT, "PRODUCT_DELETED", "Cannot set homepage flags on deleted product");
        }

        if (req.bestDeal()) {
            enforceFlagLimit(ProductFlagType.BEST_DEAL,
                    productRepository.countByFlagBestDealTrueAndDeletedAtIsNullAndIdNot(productId));
        }
        if (req.adOne()) {
            enforceFlagLimit(ProductFlagType.AD_ONE,
                    productRepository.countByFlagAdOneTrueAndDeletedAtIsNullAndIdNot(productId));
        }
        if (req.featured()) {
            enforceFlagLimit(ProductFlagType.FEATURED,
                    productRepository.countByFlagFeaturedTrueAndDeletedAtIsNullAndIdNot(productId));
        }
        if (req.trending()) {
            enforceFlagLimit(ProductFlagType.TRENDING,
                    productRepository.countByFlagTrendingTrueAndDeletedAtIsNullAndIdNot(productId));
        }

        product.updateFlags(req.bestDeal(), req.adOne(), req.featured(), req.trending(), Instant.now());
        Product saved = productRepository.save(product);
        return toProductResponse(saved, normalizeLocale(locale), loadMediaForProduct(saved.getId()));
    }

    @Transactional
    public ProductResponse updateProductStatus(UUID productId, boolean active, String locale) {
        Product product = productRepository.findWithDetailsById(productId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Product not found"));
        if (product.isDeleted()) {
            throw new DomainException(HttpStatus.CONFLICT, "PRODUCT_DELETED", "Restore product before changing status");
        }
        product.setActive(active, Instant.now());
        Product saved = productRepository.save(product);
        return toProductResponse(saved, normalizeLocale(locale), loadMediaForProduct(saved.getId()));
    }

    @Transactional
    public void softDeleteProduct(UUID productId) {
        Product product = productRepository.findWithDetailsById(productId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Product not found"));
        if (!product.isDeleted()) {
            product.softDelete(Instant.now());
            productRepository.save(product);
        }
    }

    @Transactional
    public ProductResponse restoreProduct(UUID productId, String locale) {
        Product product = productRepository.findWithDetailsById(productId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Product not found"));
        if (!product.isDeleted()) {
            return toProductResponse(product, normalizeLocale(locale), loadMediaForProduct(product.getId()));
        }
        product.restore(Instant.now());
        Product saved = productRepository.save(product);
        return toProductResponse(saved, normalizeLocale(locale), loadMediaForProduct(saved.getId()));
    }

    @Transactional
    public void hardDeleteProduct(UUID productId, HardDeleteProductRequest req) {
        Product product = productRepository.findWithDetailsById(productId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Product not found"));
        if (!product.isDeleted()) {
            throw new DomainException(HttpStatus.CONFLICT, "ITEM_NOT_IN_TRASH", "Product must be in trash before permanent deletion");
        }
        verifyPasswordIfConfigured(req.confirmPassword());

        String expectedConfirm = req.confirmProductName().trim();
        boolean matchesAnyTranslation = product.getTranslations().stream()
                .anyMatch(t -> t.getName().equalsIgnoreCase(expectedConfirm));
        if (!matchesAnyTranslation) {
            throw new DomainException(
                    HttpStatus.BAD_REQUEST,
                    "VALIDATION_FAILED",
                    "Confirmation product name does not match the target product"
            );
        }

        String imageUrl = product.getPrimaryImageUrl();
        String displayName = product.resolveTranslation("ar").getName();
        ProductMediaRepository mediaRepo = mediaRepoOrNull();
        if (mediaRepo != null) {
            mediaRepo.deleteAllByProductId(productId);
        }
        productRepository.delete(product);
        notifyHardDeleteHook("PRODUCT", productId.toString(), displayName, imageUrl);
    }

    private ProductMediaRepository mediaRepoOrNull() {
        return productMediaRepositoryProvider == null ? null : productMediaRepositoryProvider.getIfAvailable();
    }

    private List<ProductMediaItemResponse> replaceMediaGalleryIfProvided(
            UUID productId,
            List<ProductMediaItemRequest> requested,
            Instant now
    ) {
        ProductMediaRepository repo = mediaRepoOrNull();
        if (repo == null || requested == null) {
            return loadMediaForProduct(productId);
        }
        repo.deleteAllByProductId(productId);
        if (requested.isEmpty()) {
            return List.of();
        }
        Set<String> seenUrls = new LinkedHashSet<>();
        List<ProductMedia> toSave = new ArrayList<>();
        int index = 0;
        for (ProductMediaItemRequest item : requested) {
            if (item == null || item.url() == null || item.url().isBlank()) {
                continue;
            }
            String cleanUrl = item.url().trim();
            if (!seenUrls.add(cleanUrl)) {
                continue;
            }
            int order = item.sortOrder() != null ? item.sortOrder() : index;
            toSave.add(ProductMedia.create(productId, cleanUrl, item.mediaKind(), order, now));
            index++;
        }
        if (toSave.isEmpty()) {
            return List.of();
        }
        return repo.saveAll(toSave).stream()
                .map(this::toMediaResponse)
                .toList();
    }

    private List<ProductMediaItemResponse> loadMediaForProduct(UUID productId) {
        ProductMediaRepository repo = mediaRepoOrNull();
        if (repo == null || productId == null) {
            return List.of();
        }
        return repo.findAllByProductIdOrderBySortOrderAscCreatedAtAsc(productId).stream()
                .map(this::toMediaResponse)
                .toList();
    }

    private Map<UUID, List<ProductMediaItemResponse>> loadMediaByProductIds(Collection<UUID> productIds) {
        ProductMediaRepository repo = mediaRepoOrNull();
        if (repo == null || productIds == null || productIds.isEmpty()) {
            return Map.of();
        }
        return repo.findAllByProductIdInOrderBySortOrderAscCreatedAtAsc(productIds).stream()
                .collect(Collectors.groupingBy(
                        ProductMedia::getProductId,
                        Collectors.mapping(this::toMediaResponse, Collectors.toList())
                ));
    }

    private ProductMediaItemResponse toMediaResponse(ProductMedia m) {
        return productMediaMapper.toResponse(m);
    }

    private static String resolvePrimaryImage(String explicitPrimary, List<ProductMediaItemRequest> gallery) {
        if (explicitPrimary != null && !explicitPrimary.isBlank()) {
            return explicitPrimary.trim();
        }
        if (gallery != null) {
            for (ProductMediaItemRequest item : gallery) {
                if (item != null && item.url() != null && !item.url().isBlank()) {
                    String kind = ProductMedia.normalizeKind(item.mediaKind(), item.url());
                    if ("IMAGE".equals(kind)) {
                        return item.url().trim();
                    }
                }
            }
        }
        return null;
    }

    private void verifyPasswordIfConfigured(String rawPassword) {
        CurrentUserPasswordVerifier verifier = passwordVerifierProvider == null ? null : passwordVerifierProvider.getIfAvailable();
        if (verifier != null) {
            verifier.verifyCurrentUserPassword(rawPassword);
        }
    }

    private void notifyHardDeleteHook(String entityType, String entityId, String displayName, String mediaUrl) {
        CatalogHardDeleteHook hook = hardDeleteHookProvider == null ? null : hardDeleteHookProvider.getIfAvailable();
        if (hook != null) {
            hook.onHardDeleted(entityType, entityId, displayName, mediaUrl);
        }
    }

    private void enforceFlagLimit(ProductFlagType flagType, long activeCountExcludingSelf) {
        if (activeCountExcludingSelf >= flagType.maxAllowed()) {
            throw new DomainException(
                    HttpStatus.CONFLICT,
                    "PRODUCT_FLAG_LIMIT_REACHED",
                    "Maximum allowed active products reached for flag " + flagType.name(),
                    Map.of(
                            "flag", flagType.name(),
                            "maxAllowed", flagType.maxAllowed(),
                            "currentCount", activeCountExcludingSelf
                    )
            );
        }
    }

    private List<ProductResponse> hydrateProductsInOrder(List<UUID> orderedIds, String resolvedLocale) {
        if (orderedIds.isEmpty()) {
            return List.of();
        }
        Map<UUID, Product> byId = productRepository.findAllWithDetailsByIdIn(orderedIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        Map<UUID, List<ProductMediaItemResponse>> mediaByProduct = loadMediaByProductIds(orderedIds);
        return orderedIds.stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .map(p -> toProductResponse(p, resolvedLocale, mediaByProduct.getOrDefault(p.getId(), List.of())))
                .toList();
    }

    private CategoryResponse toCategoryResponse(Category category, String locale) {
        CategoryTranslation resolved = category.resolveTranslation(locale);
        CategoryTranslation ar = findCategoryTranslation(category, "ar");
        CategoryTranslation en = findCategoryTranslation(category, "en");
        return new CategoryResponse(
                category.getId(),
                category.getSlug(),
                resolved.getName(),
                resolved.getDescription(),
                ar != null ? ar.getName() : resolved.getName(),
                en != null ? en.getName() : null,
                ar != null ? ar.getDescription() : null,
                en != null ? en.getDescription() : null,
                category.getSortOrder(),
                category.isActive(),
                category.isDeleted(),
                category.getDeletedAt()
        );
    }

    private ProductResponse toProductResponse(
            Product product,
            String locale,
            List<ProductMediaItemResponse> mediaGallery
    ) {
        ProductTranslation resolved = product.resolveTranslation(locale);
        ProductTranslation ar = findProductTranslation(product, "ar");
        ProductTranslation en = findProductTranslation(product, "en");
        CategoryTranslation catResolved = product.getCategory().resolveTranslation(locale);

        Brand brand = product.getBrand();
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getSlug(),
                product.getCategory().getId(),
                product.getCategory().getSlug(),
                catResolved.getName(),
                resolved.getName(),
                resolved.getShortDescription(),
                resolved.getDescription(),
                resolved.getSpecifications(),
                ar != null ? ar.getName() : resolved.getName(),
                en != null ? en.getName() : null,
                ar != null ? ar.getShortDescription() : null,
                en != null ? en.getShortDescription() : null,
                ar != null ? ar.getDescription() : null,
                en != null ? en.getDescription() : null,
                ar != null ? ar.getSpecifications() : null,
                en != null ? en.getSpecifications() : null,
                product.originalPriceMoney().amount(),
                product.promoPriceMoney() != null ? product.promoPriceMoney().amount() : null,
                product.effectivePriceMoney().amount(),
                product.getCurrencyCode(),
                product.isOnPromo(),
                product.isInStock(),
                product.getStockQuantity(),
                product.getPrimaryImageUrl(),
                new ProductFlagsResponse(
                        product.isFlagBestDeal(),
                        product.isFlagAdOne(),
                        product.isFlagFeatured(),
                        product.isFlagTrending()
                ),
                product.isActive(),
                product.isDeleted(),
                product.getDeletedAt(),
                product.getVersion(),
                product.getCreatedAt(),
                product.getUpdatedAt(),
                brand != null ? brand.getId() : null,
                brand != null ? brand.getSlug() : null,
                brand != null ? brand.resolveName(locale) : null,
                mediaGallery == null ? List.of() : mediaGallery
        );
    }

    private Brand resolveBrandOrNull(Long brandId) {
        if (brandId == null || brandRepository == null) {
            return null;
        }
        return brandRepository.findById(brandId)
                .filter(b -> !b.isDeleted())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "BRAND_NOT_FOUND", "Brand not found"));
    }

    private static CategoryTranslation findCategoryTranslation(Category category, String locale) {
        return category.getTranslations().stream()
                .filter(t -> t.getLocale().equalsIgnoreCase(locale))
                .findFirst()
                .orElse(null);
    }

    private static ProductTranslation findProductTranslation(Product product, String locale) {
        return product.getTranslations().stream()
                .filter(t -> t.getLocale().equalsIgnoreCase(locale))
                .findFirst()
                .orElse(null);
    }

    public static String normalizeLocale(String acceptLanguage) {
        if (acceptLanguage == null || acceptLanguage.isBlank()) {
            return "ar";
        }
        String primary = acceptLanguage.split(",")[0].trim().toLowerCase(Locale.ROOT);
        return primary.startsWith("en") ? "en" : "ar";
    }
}