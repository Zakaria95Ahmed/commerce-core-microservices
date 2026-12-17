package com.ecommerce.inventory.web.dto;

import com.ecommerce.inventory.domain.model.StockMovementType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class InventoryDtos {

    private InventoryDtos() {
    }

    public record RecordStockMovementRequest(
            @NotNull UUID productId,
            @NotNull StockMovementType movementType,
            int quantity,
            @Size(max = 120) String referenceCode,
            @Size(max = 500) String note
    ) {
    }

    public record StockMovementResponse(
            UUID id,
            UUID productId,
            String sku,
            String productName,
            StockMovementType movementType,
            int quantityDelta,
            int balanceAfter,
            String referenceCode,
            String note,
            String createdBy,
            Instant createdAt
    ) {
    }

    public record StockMovementPageResponse(
            List<StockMovementResponse> items,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {
    }
}