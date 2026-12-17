package com.ecommerce.ordering.web;

import com.ecommerce.ordering.application.OrderService;
import com.ecommerce.ordering.domain.model.OrderStatus;
import com.ecommerce.ordering.web.dto.OrderDtos.HardDeleteOrderRequest;
import com.ecommerce.ordering.web.dto.OrderDtos.OrderPageResponse;
import com.ecommerce.ordering.web.dto.OrderDtos.OrderResponse;
import com.ecommerce.ordering.web.dto.OrderDtos.PlaceOrderRequest;
import com.ecommerce.ordering.web.dto.OrderDtos.UpdateOrderStatusRequest;
import com.ecommerce.ordering.web.dto.ShippingDtos.AssignOrderShipmentRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/orders")
public class OrderAdminController {

    private final OrderService orderService;

    public OrderAdminController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('order:read')")
    public OrderPageResponse listOrders(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "status", required = false) OrderStatus status,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return orderService.listAdminOrders(q, status, page, size, acceptLanguage);
    }

    @GetMapping("/trash")
    @PreAuthorize("hasAuthority('order:read')")
    public OrderPageResponse listTrashedOrders(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return orderService.listTrashedOrders(q, page, size, acceptLanguage);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('order:status:update')")
    public ResponseEntity<OrderResponse> createOrder(
            @Valid @RequestBody PlaceOrderRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(orderService.createAdminOrder(request, idempotencyKey, acceptLanguage));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('order:read')")
    public OrderResponse getOrder(
            @PathVariable("id") UUID id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return orderService.getAdminOrder(id, acceptLanguage);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('order:status:update')")
    public OrderResponse updateStatus(
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateOrderStatusRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return orderService.updateOrderStatus(id, request, acceptLanguage);
    }

    @PatchMapping("/{id}/shipment")
    @PreAuthorize("hasAuthority('order:status:update')")
    public OrderResponse assignShipment(
            @PathVariable("id") UUID id,
            @Valid @RequestBody AssignOrderShipmentRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return orderService.assignShipment(id, request, acceptLanguage);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('order:delete:soft')")
    public ResponseEntity<Void> softDeleteOrder(@PathVariable("id") UUID id) {
        orderService.softDeleteOrder(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/restore")
    @PreAuthorize("hasAuthority('order:restore')")
    public OrderResponse restoreOrder(
            @PathVariable("id") UUID id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return orderService.restoreOrder(id, acceptLanguage);
    }

    @PostMapping("/{id}/hard-delete")
    @PreAuthorize("hasAuthority('order:delete:hard')")
    public ResponseEntity<Void> hardDeleteOrder(
            @PathVariable("id") UUID id,
            @Valid @RequestBody HardDeleteOrderRequest request
    ) {
        orderService.hardDeleteOrder(id, request);
        return ResponseEntity.noContent().build();
    }
}