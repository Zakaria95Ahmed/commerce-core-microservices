package com.ecommerce.erp.web.dto;

import com.ecommerce.erp.domain.model.PurchaseOrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ErpDtos {

    private ErpDtos() {
    }

    public record SaveSupplierRequest(
            @NotBlank @Size(max = 50) String code,
            @NotBlank @Size(max = 160) String nameAr,
            @Size(max = 160) String nameEn,
            @Size(max = 160) String contactName,
            @Size(max = 40) String phone,
            @Size(max = 180) String email,
            @Size(max = 400) String address,
            boolean active
    ) {
    }

    public record SupplierResponse(
            UUID id,
            String code,
            String name,
            String nameAr,
            String nameEn,
            String contactName,
            String phone,
            String email,
            String address,
            boolean active,
            Instant createdAt
    ) {
    }

    public record CreatePurchaseOrderItemRequest(
            @NotNull UUID productId,
            @NotBlank @Size(max = 80) String sku,
            @NotBlank @Size(max = 200) String productName,
            @Min(1) int quantity,
            @NotNull @DecimalMin("0.01") BigDecimal unitCost
    ) {
    }

    public record CreatePurchaseOrderRequest(
            @NotNull UUID supplierId,
            @NotBlank @Size(min = 3, max = 3) String currencyCode,
            @Size(max = 500) String notes,
            @NotEmpty @Valid List<CreatePurchaseOrderItemRequest> items
    ) {
    }

    public record UpdatePurchaseOrderStatusRequest(
            @NotNull PurchaseOrderStatus status
    ) {
    }

    public record PurchaseOrderItemResponse(
            UUID id,
            UUID productId,
            String sku,
            String productName,
            int quantity,
            BigDecimal unitCost,
            BigDecimal lineTotal
    ) {
    }

    public record PurchaseOrderResponse(
            UUID id,
            String poNumber,
            UUID supplierId,
            String supplierName,
            PurchaseOrderStatus status,
            List<PurchaseOrderStatus> allowedNextStatuses,
            String currencyCode,
            BigDecimal totalCost,
            String notes,
            String createdBy,
            Instant orderedAt,
            Instant receivedAt,
            List<PurchaseOrderItemResponse> items,
            Instant createdAt
    ) {
    }
}