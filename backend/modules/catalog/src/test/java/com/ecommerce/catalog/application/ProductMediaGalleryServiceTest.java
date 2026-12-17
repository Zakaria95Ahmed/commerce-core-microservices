package com.ecommerce.catalog.application;

import com.ecommerce.catalog.domain.entity.Category;
import com.ecommerce.catalog.domain.entity.Product;
import com.ecommerce.catalog.domain.entity.ProductMedia;
import com.ecommerce.catalog.infrastructure.persistence.CategoryRepository;
import com.ecommerce.catalog.infrastructure.persistence.ProductMediaRepository;
import com.ecommerce.catalog.infrastructure.persistence.ProductRepository;
import com.ecommerce.catalog.web.dto.CatalogRequests.CreateProductRequest;
import com.ecommerce.catalog.web.dto.CatalogRequests.ProductMediaItemRequest;
import com.ecommerce.catalog.web.dto.CatalogResponses.ProductResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProductMediaGalleryServiceTest {

    @SuppressWarnings("unchecked")
    @Test
    void shouldPersistDeduplicatedMultiMediaGalleryAndInferKinds() {
        CategoryRepository catRepo = mock(CategoryRepository.class);
        ProductRepository prodRepo = mock(ProductRepository.class);
        ProductMediaRepository mediaRepo = mock(ProductMediaRepository.class);
        ObjectProvider<ProductMediaRepository> mediaProvider = mock(ObjectProvider.class);
        when(mediaProvider.getIfAvailable()).thenReturn(mediaRepo);

        Category cat = Category.create("smart-watches", "ساعات ذكية", null, "Smart Watches", null, 1, Instant.now());
        when(catRepo.findWithTranslationsById(1L)).thenReturn(Optional.of(cat));
        when(prodRepo.existsBySkuIgnoreCase("WATCH-MEDIA-1")).thenReturn(false);
        when(prodRepo.existsBySlugIgnoreCase("watch-media-1")).thenReturn(false);
        when(prodRepo.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mediaRepo.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        CatalogService service = new CatalogService(catRepo, prodRepo, null, null, null, mediaProvider);
        CreateProductRequest req = new CreateProductRequest(
                "WATCH-MEDIA-1", "watch-media-1", 1L,
                "ساعة متعددة الوسائط", null, null, null,
                "Multi-Media Watch", null, null, null,
                new BigDecimal("1999.00"), null, "EGP", 5,
                null, null,
                List.of(
                        new ProductMediaItemRequest("/media/front.webp", null, 0),
                        new ProductMediaItemRequest("/media/demo.mp4", null, 1),
                        new ProductMediaItemRequest("/media/voice.mp3", null, 2),
                        new ProductMediaItemRequest("/media/front.webp", "IMAGE", 3) // duplicate ignored
                )
        );

        ProductResponse res = service.createProduct(req, "ar");
        assertThat(res.primaryImageUrl()).isEqualTo("/media/front.webp");
        assertThat(res.mediaGallery()).hasSize(3);
        assertThat(res.mediaGallery().get(0).mediaKind()).isEqualTo("IMAGE");
        assertThat(res.mediaGallery().get(1).mediaKind()).isEqualTo("VIDEO");
        assertThat(res.mediaGallery().get(2).mediaKind()).isEqualTo("AUDIO");
    }
}