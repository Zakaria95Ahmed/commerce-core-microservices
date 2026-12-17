package com.ecommerce.customer.application;

import com.ecommerce.customer.api.WishlistProductPort;
import com.ecommerce.customer.api.WishlistProductPort.WishlistProductSnapshot;
import com.ecommerce.customer.domain.entity.WishlistItem;
import com.ecommerce.customer.infrastructure.persistence.WishlistItemRepository;
import com.ecommerce.customer.web.dto.WishlistDtos.WishlistItemResponse;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedweb.error.DomainException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WishlistServiceTest {

    @SuppressWarnings("unchecked")
    @Test
    void shouldAddListAndLocalizeWishlistProduct() {
        WishlistItemRepository repo = mock(WishlistItemRepository.class);
        WishlistProductPort port = mock(WishlistProductPort.class);
        ObjectProvider<WishlistProductPort> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(port);

        UUID userId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        AuthenticatedUser user = new AuthenticatedUser(userId, "customer1", "Customer One", Set.of("CUSTOMER"), Set.of());

        WishlistProductSnapshot snap = new WishlistProductSnapshot(
                productId, "SKU-1", "smart-watch", "ساعة ذكية", "Smart Watch",
                new BigDecimal("1500.00"), new BigDecimal("1200.00"), new BigDecimal("1200.00"),
                "EGP", true, true, 8, "/media/watch.png"
        );

        when(port.existsActiveProduct(productId)).thenReturn(true);
        when(repo.findByUserIdAndProductId(userId, productId)).thenReturn(Optional.empty());
        when(repo.countByUserId(userId)).thenReturn(0L);
        when(repo.save(any(WishlistItem.class))).thenAnswer(inv -> inv.getArgument(0));
        when(port.findActiveProductsByIds(List.of(productId))).thenReturn(Map.of(productId, snap));

        WishlistService service = new WishlistService(repo, provider);
        WishlistItemResponse arRes = service.addProduct(user, productId, "ar");

        assertThat(arRes.productId()).isEqualTo(productId);
        assertThat(arRes.name()).isEqualTo("ساعة ذكية");
        assertThat(arRes.onPromo()).isTrue();
        assertThat(arRes.effectivePrice()).isEqualByComparingTo("1200.00");

        when(repo.findAllByUserIdOrderByCreatedAtDesc(userId))
                .thenReturn(List.of(WishlistItem.create(userId, productId, Instant.now())));
        List<WishlistItemResponse> enList = service.listMyWishlist(user, "en");
        assertThat(enList).hasSize(1);
        assertThat(enList.get(0).name()).isEqualTo("Smart Watch");

        service.removeProduct(user, productId);
        verify(repo).deleteByUserIdAndProductId(userId, productId);
    }

    @SuppressWarnings("unchecked")
    @Test
    void shouldRejectInactiveOrMissingProduct() {
        WishlistItemRepository repo = mock(WishlistItemRepository.class);
        WishlistProductPort port = mock(WishlistProductPort.class);
        ObjectProvider<WishlistProductPort> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(port);

        UUID userId = UUID.randomUUID();
        UUID missingId = UUID.randomUUID();
        AuthenticatedUser user = new AuthenticatedUser(userId, "customer1", "Customer One", Set.of("CUSTOMER"), Set.of());

        when(port.existsActiveProduct(missingId)).thenReturn(false);

        WishlistService service = new WishlistService(repo, provider);
        assertThatThrownBy(() -> service.addProduct(user, missingId, "ar"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Product not found");
    }
}