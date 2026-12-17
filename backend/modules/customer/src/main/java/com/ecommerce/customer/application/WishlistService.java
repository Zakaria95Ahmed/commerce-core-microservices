package com.ecommerce.customer.application;

import com.ecommerce.customer.api.WishlistProductPort;
import com.ecommerce.customer.api.WishlistProductPort.WishlistProductSnapshot;
import com.ecommerce.customer.domain.entity.WishlistItem;
import com.ecommerce.customer.infrastructure.persistence.WishlistItemRepository;
import com.ecommerce.customer.web.dto.WishlistDtos.WishlistItemResponse;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class WishlistService {

    private static final int MAX_WISHLIST_ITEMS = 100;

    private final WishlistItemRepository repository;
    private final ObjectProvider<WishlistProductPort> productPortProvider;

    public WishlistService(
            WishlistItemRepository repository,
            ObjectProvider<WishlistProductPort> productPortProvider
    ) {
        this.repository = repository;
        this.productPortProvider = productPortProvider;
    }

    @Transactional(readOnly = true)
    public List<WishlistItemResponse> listMyWishlist(AuthenticatedUser user, String acceptLanguage) {
        List<WishlistItem> items = repository.findAllByUserIdOrderByCreatedAtDesc(user.userId());
        if (items.isEmpty()) {
            return List.of();
        }
        boolean preferEn = isEnglish(acceptLanguage);
        WishlistProductPort port = productPortProvider.getIfAvailable();
        Map<UUID, WishlistProductSnapshot> snapshots = port == null
                ? Map.of()
                : port.findActiveProductsByIds(items.stream().map(WishlistItem::getProductId).toList());

        List<WishlistItemResponse> result = new ArrayList<>(items.size());
        for (WishlistItem item : items) {
            WishlistProductSnapshot snap = snapshots.get(item.getProductId());
            if (snap != null) {
                result.add(toResponse(item, snap, preferEn));
            }
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<UUID> listMyWishlistIds(AuthenticatedUser user) {
        return repository.findAllByUserIdOrderByCreatedAtDesc(user.userId()).stream()
                .map(WishlistItem::getProductId)
                .toList();
    }

    @Transactional
    public WishlistItemResponse addProduct(AuthenticatedUser user, UUID productId, String acceptLanguage) {
        if (productId == null) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Product ID is required");
        }
        WishlistProductPort port = productPortProvider.getIfAvailable();
        if (port != null && !port.existsActiveProduct(productId)) {
            throw new DomainException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Product not found or inactive");
        }

        WishlistItem item = repository.findByUserIdAndProductId(user.userId(), productId)
                .orElseGet(() -> {
                    if (repository.countByUserId(user.userId()) >= MAX_WISHLIST_ITEMS) {
                        throw new DomainException(
                                HttpStatus.CONFLICT,
                                "WISHLIST_LIMIT_REACHED",
                                "Wishlist cannot exceed " + MAX_WISHLIST_ITEMS + " items"
                        );
                    }
                    return repository.save(WishlistItem.create(user.userId(), productId, Instant.now()));
                });

        WishlistProductSnapshot snap = port == null
                ? null
                : port.findActiveProductsByIds(List.of(productId)).get(productId);
        return toResponse(item, snap, isEnglish(acceptLanguage));
    }

    @Transactional
    public List<WishlistItemResponse> syncGuestItems(
            AuthenticatedUser user,
            Collection<UUID> productIds,
            String acceptLanguage
    ) {
        if (productIds != null && !productIds.isEmpty()) {
            WishlistProductPort port = productPortProvider.getIfAvailable();
            long currentCount = repository.countByUserId(user.userId());
            for (UUID productId : productIds) {
                if (productId == null || currentCount >= MAX_WISHLIST_ITEMS) {
                    continue;
                }
                if (repository.findByUserIdAndProductId(user.userId(), productId).isPresent()) {
                    continue;
                }
                if (port == null || port.existsActiveProduct(productId)) {
                    repository.save(WishlistItem.create(user.userId(), productId, Instant.now()));
                    currentCount++;
                }
            }
        }
        return listMyWishlist(user, acceptLanguage);
    }

    @Transactional
    public void removeProduct(AuthenticatedUser user, UUID productId) {
        repository.deleteByUserIdAndProductId(user.userId(), productId);
    }

    private static WishlistItemResponse toResponse(
            WishlistItem item,
            WishlistProductSnapshot snap,
            boolean preferEn
    ) {
        if (snap == null) {
            return new WishlistItemResponse(
                    item.getId(),
                    item.getProductId(),
                    "",
                    "",
                    "",
                    null,
                    null,
                    null,
                    "EGP",
                    false,
                    false,
                    0,
                    null,
                    item.getCreatedAt()
            );
        }
        String localizedName = preferEn && snap.nameEn() != null && !snap.nameEn().isBlank()
                ? snap.nameEn()
                : snap.nameAr();
        return new WishlistItemResponse(
                item.getId(),
                item.getProductId(),
                snap.sku(),
                snap.slug(),
                localizedName,
                snap.originalPrice(),
                snap.promoPrice(),
                snap.effectivePrice(),
                snap.currencyCode(),
                snap.onPromo(),
                snap.inStock(),
                snap.stockQuantity(),
                snap.primaryImageUrl(),
                item.getCreatedAt()
        );
    }

    private static boolean isEnglish(String acceptLanguage) {
        return acceptLanguage != null && acceptLanguage.trim().toLowerCase(Locale.ROOT).startsWith("en");
    }
}