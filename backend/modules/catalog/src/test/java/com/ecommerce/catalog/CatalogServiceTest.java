package com.ecommerce.catalog;

import com.ecommerce.catalog.application.CatalogService;
import com.ecommerce.catalog.domain.entity.Category;
import com.ecommerce.catalog.domain.entity.Product;
import com.ecommerce.catalog.infrastructure.persistence.CategoryRepository;
import com.ecommerce.catalog.infrastructure.persistence.ProductRepository;
import com.ecommerce.catalog.web.dto.CatalogRequests.HardDeleteProductRequest;
import com.ecommerce.catalog.web.dto.CatalogRequests.UpdateProductFlagsRequest;
import com.ecommerce.sharedkernel.money.Money;
import com.ecommerce.sharedweb.error.DomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductRepository productRepository;

    private CatalogService catalogService;
    private Product sampleProduct;

    @BeforeEach
    void setUp() {
        catalogService = new CatalogService(categoryRepository, productRepository);
        Instant now = Instant.now();
        Category cat = Category.create("smart-watches", "ساعات ذكية", null, "Smart Watches", null, 1, now);
        sampleProduct = Product.create(
                "SW-999", "smart-watch-test", cat,
                "ساعة ذكية تجريبية", null, null, null,
                Money.of("1500.00", "EGP"), null, 10, null, now
        );
        sampleProduct.upsertTranslation("en", "Test Smart Watch", null, null, null);
    }

    @Test
    void shouldRejectBestDealFlagWith409WhenLimitReached() {
        UUID id = sampleProduct.getId();
        when(productRepository.findWithDetailsById(id)).thenReturn(Optional.of(sampleProduct));
        when(productRepository.countByFlagBestDealTrueAndDeletedAtIsNullAndIdNot(id)).thenReturn(1L);

        UpdateProductFlagsRequest req = new UpdateProductFlagsRequest(true, false, false, false);

        assertThatThrownBy(() -> catalogService.updateProductFlags(id, req, "ar"))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> {
                    DomainException de = (DomainException) ex;
                    assertThat(de.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(de.getCode()).isEqualTo("PRODUCT_FLAG_LIMIT_REACHED");
                    assertThat(de.getDetails()).containsEntry("flag", "BEST_DEAL").containsEntry("maxAllowed", 1);
                });

        verify(productRepository, never()).save(any());
    }

    @Test
    void shouldRejectTrendingFlagWith409WhenEightProductsAlreadyTrending() {
        UUID id = sampleProduct.getId();
        when(productRepository.findWithDetailsById(id)).thenReturn(Optional.of(sampleProduct));
        when(productRepository.countByFlagTrendingTrueAndDeletedAtIsNullAndIdNot(id)).thenReturn(8L);

        UpdateProductFlagsRequest req = new UpdateProductFlagsRequest(false, false, false, true);

        assertThatThrownBy(() -> catalogService.updateProductFlags(id, req, "ar"))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> {
                    DomainException de = (DomainException) ex;
                    assertThat(de.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(de.getCode()).isEqualTo("PRODUCT_FLAG_LIMIT_REACHED");
                    assertThat(de.getDetails()).containsEntry("flag", "TRENDING").containsEntry("maxAllowed", 8);
                });
    }

    @Test
    void shouldAllowUpdatingFlagsWithinLimits() {
        UUID id = sampleProduct.getId();
        when(productRepository.findWithDetailsById(id)).thenReturn(Optional.of(sampleProduct));
        when(productRepository.countByFlagFeaturedTrueAndDeletedAtIsNullAndIdNot(id)).thenReturn(2L);
        when(productRepository.countByFlagTrendingTrueAndDeletedAtIsNullAndIdNot(id)).thenReturn(5L);
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = catalogService.updateProductFlags(
                id,
                new UpdateProductFlagsRequest(false, false, true, true),
                "en"
        );

        assertThat(response.name()).isEqualTo("Test Smart Watch");
        assertThat(response.flags().featured()).isTrue();
        assertThat(response.flags().trending()).isTrue();
    }

    @Test
    void shouldRequireExactProductNameForHardDelete() {
        UUID id = sampleProduct.getId();
        sampleProduct.softDelete(java.time.Instant.now());
        when(productRepository.findWithDetailsById(id)).thenReturn(Optional.of(sampleProduct));

        assertThatThrownBy(() -> catalogService.hardDeleteProduct(id, new HardDeleteProductRequest("اسم خاطئ")))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getCode()).isEqualTo("VALIDATION_FAILED"));
        verify(productRepository, never()).delete(any());

        catalogService.hardDeleteProduct(id, new HardDeleteProductRequest("ساعة ذكية تجريبية"));
        verify(productRepository).delete(sampleProduct);
    }
}