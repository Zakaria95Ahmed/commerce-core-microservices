package com.ecommerce.catalog.web;

import com.ecommerce.catalog.application.BrandService;
import com.ecommerce.catalog.application.CatalogService;
import com.ecommerce.catalog.web.dto.CatalogRequests.CreateProductRequest;
import com.ecommerce.catalog.web.dto.CatalogRequests.HardDeleteConfirmRequest;
import com.ecommerce.catalog.web.dto.CatalogRequests.HardDeleteProductRequest;
import com.ecommerce.catalog.web.dto.CatalogRequests.SaveBrandRequest;
import com.ecommerce.catalog.web.dto.CatalogRequests.SaveCategoryRequest;
import com.ecommerce.catalog.web.dto.CatalogRequests.UpdateActiveStatusRequest;
import com.ecommerce.catalog.web.dto.CatalogRequests.UpdateProductFlagsRequest;
import com.ecommerce.catalog.web.dto.CatalogRequests.UpdateProductRequest;
import com.ecommerce.catalog.web.dto.CatalogResponses.BrandResponse;
import com.ecommerce.catalog.web.dto.CatalogResponses.CategoryResponse;
import com.ecommerce.catalog.web.dto.CatalogResponses.ProductPageResponse;
import com.ecommerce.catalog.web.dto.CatalogResponses.ProductResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/catalog")
public class CatalogAdminController {

    private final CatalogService catalogService;
    private final BrandService brandService;

    public CatalogAdminController(CatalogService catalogService, BrandService brandService) {
        this.catalogService = catalogService;
        this.brandService = brandService;
    }

    // ---------- Categories ----------

    @GetMapping("/categories")
    @PreAuthorize("hasAuthority('product:read')")
    public List<CategoryResponse> listCategories(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return catalogService.listCategories(acceptLanguage, false);
    }

    @GetMapping("/categories/trash")
    @PreAuthorize("hasAuthority('product:read')")
    public List<CategoryResponse> listTrashedCategories(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return catalogService.listTrashedCategories(acceptLanguage);
    }

    @GetMapping("/categories/{id}")
    @PreAuthorize("hasAuthority('product:read')")
    public CategoryResponse getCategory(
            @PathVariable("id") Long id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return catalogService.getAdminCategoryById(id, acceptLanguage);
    }

    @PostMapping("/categories")
    @PreAuthorize("hasAuthority('product:create')")
    public ResponseEntity<CategoryResponse> createCategory(
            @Valid @RequestBody SaveCategoryRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(catalogService.createCategory(request, acceptLanguage));
    }

    @PutMapping("/categories/{id}")
    @PreAuthorize("hasAuthority('product:update')")
    public CategoryResponse updateCategory(
            @PathVariable("id") Long id,
            @Valid @RequestBody SaveCategoryRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return catalogService.updateCategory(id, request, acceptLanguage);
    }

    @PatchMapping("/categories/{id}/status")
    @PreAuthorize("hasAuthority('product:update')")
    public CategoryResponse updateCategoryStatus(
            @PathVariable("id") Long id,
            @RequestBody UpdateActiveStatusRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return catalogService.updateCategoryStatus(id, request.active(), acceptLanguage);
    }

    @DeleteMapping("/categories/{id}")
    @PreAuthorize("hasAuthority('product:delete:soft')")
    public ResponseEntity<Void> softDeleteCategory(@PathVariable("id") Long id) {
        catalogService.softDeleteCategory(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/categories/{id}/restore")
    @PreAuthorize("hasAuthority('product:restore')")
    public CategoryResponse restoreCategory(
            @PathVariable("id") Long id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return catalogService.restoreCategory(id, acceptLanguage);
    }

    @PostMapping("/categories/{id}/hard-delete")
    @PreAuthorize("hasAuthority('product:delete:hard')")
    public ResponseEntity<Void> hardDeleteCategory(
            @PathVariable("id") Long id,
            @Valid @RequestBody HardDeleteConfirmRequest request
    ) {
        catalogService.hardDeleteCategory(id, request);
        return ResponseEntity.noContent().build();
    }

    // ---------- Brands ----------

    @GetMapping("/brands")
    @PreAuthorize("hasAuthority('product:read')")
    public List<BrandResponse> listBrands(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return brandService.listBrands(acceptLanguage, false);
    }

    @GetMapping("/brands/trash")
    @PreAuthorize("hasAuthority('product:read')")
    public List<BrandResponse> listTrashedBrands(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return brandService.listTrashedBrands(acceptLanguage);
    }

    @GetMapping("/brands/{id}")
    @PreAuthorize("hasAuthority('product:read')")
    public BrandResponse getBrand(
            @PathVariable("id") Long id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return brandService.getById(id, acceptLanguage);
    }

    @PostMapping("/brands")
    @PreAuthorize("hasAuthority('product:create')")
    public ResponseEntity<BrandResponse> createBrand(
            @Valid @RequestBody SaveBrandRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(brandService.createBrand(request, acceptLanguage));
    }

    @PutMapping("/brands/{id}")
    @PreAuthorize("hasAuthority('product:update')")
    public BrandResponse updateBrand(
            @PathVariable("id") Long id,
            @Valid @RequestBody SaveBrandRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return brandService.updateBrand(id, request, acceptLanguage);
    }

    @PatchMapping("/brands/{id}/status")
    @PreAuthorize("hasAuthority('product:update')")
    public BrandResponse updateBrandStatus(
            @PathVariable("id") Long id,
            @RequestBody UpdateActiveStatusRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return brandService.updateBrandStatus(id, request.active(), acceptLanguage);
    }

    @DeleteMapping("/brands/{id}")
    @PreAuthorize("hasAuthority('product:delete:soft')")
    public ResponseEntity<Void> softDeleteBrand(@PathVariable("id") Long id) {
        brandService.softDeleteBrand(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/brands/{id}/restore")
    @PreAuthorize("hasAuthority('product:restore')")
    public BrandResponse restoreBrand(
            @PathVariable("id") Long id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return brandService.restoreBrand(id, acceptLanguage);
    }

    @PostMapping("/brands/{id}/hard-delete")
    @PreAuthorize("hasAuthority('product:delete:hard')")
    public ResponseEntity<Void> hardDeleteBrand(
            @PathVariable("id") Long id,
            @Valid @RequestBody HardDeleteConfirmRequest request
    ) {
        brandService.hardDeleteBrand(id, request);
        return ResponseEntity.noContent().build();
    }

    // ---------- Products ----------

    @GetMapping("/products")
    @PreAuthorize("hasAuthority('product:read')")
    public ProductPageResponse listProducts(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "category", required = false) String categorySlug,
            @RequestParam(value = "onPromo", defaultValue = "false") boolean onPromo,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return catalogService.searchProducts(q, categorySlug, onPromo, false, page, size, acceptLanguage);
    }

    @GetMapping("/products/trash")
    @PreAuthorize("hasAuthority('product:read')")
    public ProductPageResponse listTrash(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return catalogService.listTrashedProducts(q, page, size, acceptLanguage);
    }

    @GetMapping("/products/{id}")
    @PreAuthorize("hasAuthority('product:read')")
    public ProductResponse getById(
            @PathVariable("id") UUID id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return catalogService.getAdminProductById(id, acceptLanguage);
    }

    @PostMapping("/products")
    @PreAuthorize("hasAuthority('product:create')")
    public ResponseEntity<ProductResponse> create(
            @Valid @RequestBody CreateProductRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.createProduct(request, acceptLanguage));
    }

    @PutMapping("/products/{id}")
    @PreAuthorize("hasAuthority('product:update')")
    public ProductResponse update(
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateProductRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return catalogService.updateProduct(id, request, acceptLanguage);
    }

    @PatchMapping("/products/{id}/flags")
    @PreAuthorize("hasAuthority('product:flag:manage')")
    public ProductResponse updateFlags(
            @PathVariable("id") UUID id,
            @RequestBody UpdateProductFlagsRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return catalogService.updateProductFlags(id, request, acceptLanguage);
    }

    @PatchMapping("/products/{id}/status")
    @PreAuthorize("hasAuthority('product:update')")
    public ProductResponse updateProductStatus(
            @PathVariable("id") UUID id,
            @RequestBody UpdateActiveStatusRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return catalogService.updateProductStatus(id, request.active(), acceptLanguage);
    }

    @DeleteMapping("/products/{id}")
    @PreAuthorize("hasAuthority('product:delete:soft')")
    public ResponseEntity<Void> softDelete(@PathVariable("id") UUID id) {
        catalogService.softDeleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/products/{id}/restore")
    @PreAuthorize("hasAuthority('product:restore')")
    public ProductResponse restore(
            @PathVariable("id") UUID id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return catalogService.restoreProduct(id, acceptLanguage);
    }

    @PostMapping("/products/{id}/hard-delete")
    @PreAuthorize("hasAuthority('product:delete:hard')")
    public ResponseEntity<Void> hardDelete(
            @PathVariable("id") UUID id,
            @Valid @RequestBody HardDeleteProductRequest request
    ) {
        catalogService.hardDeleteProduct(id, request);
        return ResponseEntity.noContent().build();
    }
}