package com.ecommerce.catalog.application;

import com.ecommerce.catalog.api.CatalogHardDeleteHook;
import com.ecommerce.catalog.domain.entity.Category;
import com.ecommerce.catalog.domain.entity.Product;
import com.ecommerce.catalog.infrastructure.persistence.BrandRepository;
import com.ecommerce.catalog.infrastructure.persistence.CategoryRepository;
import com.ecommerce.catalog.infrastructure.persistence.ProductRepository;
import com.ecommerce.catalog.web.dto.CatalogRequests.HardDeleteProductRequest;
import com.ecommerce.sharedkernel.money.Money;
import com.ecommerce.sharedsecurity.CurrentUserPasswordVerifier;
import com.ecommerce.sharedweb.error.DomainException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CatalogHardDeleteSecurityTest {

    @Test
    void hardDeleteRequiresTrashStateAndValidAdminPasswordAndCallsHook() {
        CategoryRepository catRepo = mock(CategoryRepository.class);
        ProductRepository prodRepo = mock(ProductRepository.class);
        BrandRepository brandRepo = mock(BrandRepository.class);
        CurrentUserPasswordVerifier verifier = mock(CurrentUserPasswordVerifier.class);
        CatalogHardDeleteHook hook = mock(CatalogHardDeleteHook.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<CurrentUserPasswordVerifier> verifierProvider = mock(ObjectProvider.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<CatalogHardDeleteHook> hookProvider = mock(ObjectProvider.class);
        when(verifierProvider.getIfAvailable()).thenReturn(verifier);
        when(hookProvider.getIfAvailable()).thenReturn(hook);

        CatalogService service = new CatalogService(catRepo, prodRepo, brandRepo, verifierProvider, hookProvider);

        Instant now = Instant.now();
        Category cat = Category.create("phones", "هواتف", null, "Phones", null, 1, now);
        Product prod = Product.create(
                "SKU-1", "phone-1", cat, "هاتف تجريبي", null, null, null,
                Money.of(new BigDecimal("1000"), "EGP"), null, 5, "/media/p1.png", now
        );
        UUID id = prod.getId();
        when(prodRepo.findWithDetailsById(id)).thenReturn(Optional.of(prod));

        // 1. Not in trash -> rejected with ITEM_NOT_IN_TRASH
        assertThatThrownBy(() -> service.hardDeleteProduct(id, new HardDeleteProductRequest("هاتف تجريبي", "Admin@12345")))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("trash");
        verify(prodRepo, never()).delete(prod);

        // 2. Soft-delete first, then wrong password -> rejected
        prod.softDelete(now);
        doThrow(new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_PASSWORD", "Wrong password"))
                .when(verifier).verifyCurrentUserPassword("wrong-pass");
        assertThatThrownBy(() -> service.hardDeleteProduct(id, new HardDeleteProductRequest("هاتف تجريبي", "wrong-pass")))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Wrong password");
        verify(prodRepo, never()).delete(prod);

        // 3. Correct password + matching name -> deletes and calls cleanup/audit hook
        service.hardDeleteProduct(id, new HardDeleteProductRequest("هاتف تجريبي", "Admin@12345"));
        verify(prodRepo).delete(prod);
        verify(hook).onHardDeleted("PRODUCT", id.toString(), "هاتف تجريبي", "/media/p1.png");
    }
}