package com.ecommerce.ordering.web.dto;

import com.ecommerce.ordering.domain.model.OrderStatus;
import com.ecommerce.ordering.domain.model.PaymentMethod;
import com.ecommerce.ordering.domain.model.PaymentStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class OrderDtos {

    private OrderDtos() {
    }

    public record PlaceOrderItemRequest(
            @NotNull UUID productId,
            @Min(1) int quantity
    ) {
    }

    public record PlaceOrderRequest(
            @NotBlank @Size(max = 160) String customerName,
            @NotBlank @Email @Size(max = 180) String customerEmail,
            @NotBlank @Size(max = 40) String customerPhone,
            @NotBlank @Size(max = 120) String shippingCity,
            @NotBlank @Size(max = 500) String shippingAddress,
            @Size(max = 500) String shippingNotes,
            @Size(max = 50) String couponCode,
            @NotNull PaymentMethod paymentMethod,
            @NotEmpty List<@Valid PlaceOrderItemRequest> items
    ) {
    }

    public record UpdateOrderStatusRequest(
            @NotNull OrderStatus status,
            @Size(max = 500) String note
    ) {
    }

    public record HardDeleteOrderRequest(
            @NotBlank(message = "Confirmation order number is required")
            String confirmOrderNumber,
            @NotBlank(message = "Current admin password is required")
            String confirmPassword
    ) {
        public HardDeleteOrderRequest(String confirmOrderNumber) {
            this(confirmOrderNumber, null);
        }
    }

    public record OrderItemResponse(
            UUID id,
            UUID productId,
            String sku,
            String productSlug,
            String productName,
            String primaryImageUrl,
            BigDecimal unitPrice,
            int quantity,
            BigDecimal lineTotal
    ) {
    }

    public record OrderStatusHistoryResponse(
            UUID id,
            OrderStatus fromStatus,
            OrderStatus toStatus,
            String note,
            String changedBy,
            Instant changedAt
    ) {
    }

    public record OrderResponse(
            UUID id,
            UUID trackingCode,
            String orderNumber,
            String customerName,
            String customerEmail,
            String customerPhone,
            String shippingCity,
            String shippingAddress,
            String shippingNotes,
            PaymentMethod paymentMethod,
            PaymentStatus paymentStatus,
            String paymentReference,
            OrderStatus orderStatus,
            List<OrderStatus> allowedNextStatuses,
            String currencyCode,
            String couponCode,
            BigDecimal discountAmount,
            BigDecimal subtotalAmount,
            BigDecimal shippingAmount,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            int totalItemsCount,
            List<OrderItemResponse> items,
            List<OrderStatusHistoryResponse> statusHistory,
            boolean deleted,
            Instant deletedAt,
            Instant createdAt,
            Instant updatedAt,
            String shippingZoneCode,
            String shippingZoneName,
            String carrierCode,
            String carrierName,
            String carrierTrackingNumber,
            String carrierTrackingUrl,
            String estimatedDeliveryDays
    ) {
        public OrderResponse(
                UUID id, UUID trackingCode, String orderNumber, String customerName,
                String customerEmail, String customerPhone, String shippingCity, String shippingAddress,
                String shippingNotes, PaymentMethod paymentMethod, PaymentStatus paymentStatus,
                String paymentReference, OrderStatus orderStatus, List<OrderStatus> allowedNextStatuses,
                String currencyCode, String couponCode, BigDecimal discountAmount, BigDecimal subtotalAmount,
                BigDecimal shippingAmount, BigDecimal taxAmount, BigDecimal totalAmount, int totalItemsCount,
                List<OrderItemResponse> items, List<OrderStatusHistoryResponse> statusHistory,
                boolean deleted, Instant deletedAt, Instant createdAt, Instant updatedAt
        ) {
            this(
                    id, trackingCode, orderNumber, customerName, customerEmail, customerPhone,
                    shippingCity, shippingAddress, shippingNotes, paymentMethod, paymentStatus, paymentReference,
                    orderStatus, allowedNextStatuses, currencyCode, couponCode, discountAmount,
                    subtotalAmount, shippingAmount, taxAmount, totalAmount, totalItemsCount,
                    items, statusHistory, deleted, deletedAt, createdAt, updatedAt,
                    null, null, null, null, null, null, null
            );
        }

        public OrderResponse(
                UUID id, UUID trackingCode, String orderNumber, String customerName,
                String customerEmail, String customerPhone, String shippingCity, String shippingAddress,
                String shippingNotes, PaymentMethod paymentMethod, PaymentStatus paymentStatus,
                String paymentReference, OrderStatus orderStatus, List<OrderStatus> allowedNextStatuses,
                String currencyCode, String couponCode, BigDecimal discountAmount, BigDecimal subtotalAmount,
                BigDecimal shippingAmount, BigDecimal taxAmount, BigDecimal totalAmount, int totalItemsCount,
                List<OrderItemResponse> items, List<OrderStatusHistoryResponse> statusHistory,
                Instant createdAt, Instant updatedAt
        ) {
            this(
                    id, trackingCode, orderNumber, customerName, customerEmail, customerPhone,
                    shippingCity, shippingAddress, shippingNotes, paymentMethod, paymentStatus, paymentReference,
                    orderStatus, allowedNextStatuses, currencyCode, couponCode, discountAmount,
                    subtotalAmount, shippingAmount, taxAmount, totalAmount, totalItemsCount,
                    items, statusHistory, false, null, createdAt, updatedAt,
                    null, null, null, null, null, null, null
            );
        }
    }

    public record OrderPageResponse(
            List<OrderResponse> items,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {
    }
}