package com.ecommerce.inventory.web;

import com.ecommerce.inventory.application.InventoryService;
import com.ecommerce.inventory.domain.model.StockMovementType;
import com.ecommerce.inventory.web.dto.InventoryDtos.RecordStockMovementRequest;
import com.ecommerce.inventory.web.dto.InventoryDtos.StockMovementPageResponse;
import com.ecommerce.inventory.web.dto.InventoryDtos.StockMovementResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/inventory")
public class InventoryAdminController {

    private final InventoryService inventoryService;

    public InventoryAdminController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/movements")
    @PreAuthorize("hasAuthority('inventory:read')")
    public StockMovementPageResponse listMovements(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "type", required = false) StockMovementType type,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "30") int size,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return inventoryService.listMovements(q, type, page, size, acceptLanguage);
    }

    @PostMapping("/movements")
    @PreAuthorize("hasAuthority('inventory:manage')")
    public ResponseEntity<StockMovementResponse> recordMovement(
            @Valid @RequestBody RecordStockMovementRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(inventoryService.recordMovement(request, acceptLanguage));
    }
}