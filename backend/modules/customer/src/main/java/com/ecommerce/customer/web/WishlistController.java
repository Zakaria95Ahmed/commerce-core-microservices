package com.ecommerce.customer.web;

import com.ecommerce.customer.application.WishlistService;
import com.ecommerce.customer.web.dto.WishlistDtos.SyncWishlistRequest;
import com.ecommerce.customer.web.dto.WishlistDtos.WishlistItemResponse;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/customer/wishlist")
public class WishlistController {

    private final WishlistService wishlistService;

    public WishlistController(WishlistService wishlistService) {
        this.wishlistService = wishlistService;
    }

    @GetMapping
    public List<WishlistItemResponse> listMyWishlist(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return wishlistService.listMyWishlist(requireUser(), acceptLanguage);
    }

    @GetMapping("/ids")
    public List<UUID> listMyWishlistIds() {
        return wishlistService.listMyWishlistIds(requireUser());
    }

    @PostMapping("/{productId}")
    public ResponseEntity<WishlistItemResponse> addProduct(
            @PathVariable("productId") UUID productId,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        WishlistItemResponse res = wishlistService.addProduct(requireUser(), productId, acceptLanguage);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @PostMapping("/sync")
    public List<WishlistItemResponse> syncGuestItems(
            @RequestBody(required = false) SyncWishlistRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        List<UUID> ids = request == null ? List.of() : request.productIds();
        return wishlistService.syncGuestItems(requireUser(), ids, acceptLanguage);
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<Void> removeProduct(@PathVariable("productId") UUID productId) {
        wishlistService.removeProduct(requireUser(), productId);
        return ResponseEntity.noContent().build();
    }

    private static AuthenticatedUser requireUser() {
        return AuthenticatedUser.current()
                .orElseThrow(() -> new DomainException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required"));
    }
}