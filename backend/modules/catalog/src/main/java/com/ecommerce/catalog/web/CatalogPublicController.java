package com.ecommerce.catalog.web;

import com.ecommerce.catalog.application.BrandService;
import com.ecommerce.catalog.application.CatalogService;
import com.ecommerce.catalog.web.dto.CatalogResponses.BrandResponse;
import com.ecommerce.catalog.web.dto.CatalogResponses.CategoryResponse;
import com.ecommerce.catalog.web.dto.CatalogResponses.HomepageCatalogResponse;
import com.ecommerce.catalog.web.dto.CatalogResponses.ProductPageResponse;
import com.ecommerce.catalog.web.dto.CatalogResponses.ProductResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog")
public class CatalogPublicController {

    private final CatalogService catalogService;
    private final BrandService brandService;

    public CatalogPublicController(CatalogService catalogService, BrandService brandService) {
        this.catalogService = catalogService;
        this.brandService = brandService;
    }

    @GetMapping("/categories")
    public List<CategoryResponse> listCategories(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return catalogService.listCategories(acceptLanguage, true);
    }

    @GetMapping("/brands")
    public List<BrandResponse> listBrands(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return brandService.listBrands(acceptLanguage, true);
    }

    @GetMapping("/homepage")
    public HomepageCatalogResponse getHomepage(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return catalogService.getHomepageCatalog(acceptLanguage);
    }

    @GetMapping("/products")
    public ProductPageResponse searchProducts(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "category", required = false) String categorySlug,
            @RequestParam(value = "onPromo", defaultValue = "false") boolean onPromo,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return catalogService.searchProducts(q, categorySlug, onPromo, true, page, size, acceptLanguage);
    }

    @GetMapping("/products/{slug}")
    public ProductResponse getBySlug(
            @PathVariable("slug") String slug,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return catalogService.getPublicProductBySlug(slug, acceptLanguage);
    }
}