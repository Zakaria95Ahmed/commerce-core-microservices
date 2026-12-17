package com.ecommerce.ordering.web;

import com.ecommerce.ordering.application.OrderService;
import com.ecommerce.ordering.web.dto.OrderDtos.OrderPageResponse;
import com.ecommerce.ordering.web.dto.OrderDtos.OrderResponse;
import com.ecommerce.ordering.web.dto.OrderDtos.PlaceOrderRequest;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedweb.error.DomainException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderPublicController {

    private final OrderService orderService;

    public OrderPublicController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(
            @Valid @RequestBody PlaceOrderRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        OrderResponse created = orderService.placeOrder(request, idempotencyKey, acceptLanguage);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/track/{trackingCode}")
    public OrderResponse trackOrder(
            @PathVariable("trackingCode") UUID trackingCode,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return orderService.trackByCode(trackingCode, acceptLanguage);
    }

    @GetMapping("/my")
    public OrderPageResponse myOrders(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        AuthenticatedUser current = AuthenticatedUser.current()
                .orElseThrow(() -> new DomainException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required"));
        return orderService.listMyOrders(current.userId(), page, size, acceptLanguage);
    }
}