package com.ecommerce.erp.web;

import com.ecommerce.erp.application.ErpService;
import com.ecommerce.erp.web.dto.ErpDtos.CreatePurchaseOrderRequest;
import com.ecommerce.erp.web.dto.ErpDtos.PurchaseOrderResponse;
import com.ecommerce.erp.web.dto.ErpDtos.SaveSupplierRequest;
import com.ecommerce.erp.web.dto.ErpDtos.SupplierResponse;
import com.ecommerce.erp.web.dto.ErpDtos.UpdatePurchaseOrderStatusRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/erp")
public class ErpAdminController {

    private final ErpService erpService;

    public ErpAdminController(ErpService erpService) {
        this.erpService = erpService;
    }

    @GetMapping("/suppliers")
    @PreAuthorize("hasAuthority('erp:manage')")
    public List<SupplierResponse> listSuppliers(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return erpService.listSuppliers(acceptLanguage);
    }

    @PostMapping("/suppliers")
    @PreAuthorize("hasAuthority('erp:manage')")
    public ResponseEntity<SupplierResponse> createSupplier(
            @Valid @RequestBody SaveSupplierRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(erpService.createSupplier(request, acceptLanguage));
    }

    @PutMapping("/suppliers/{id}")
    @PreAuthorize("hasAuthority('erp:manage')")
    public SupplierResponse updateSupplier(
            @PathVariable("id") UUID id,
            @Valid @RequestBody SaveSupplierRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return erpService.updateSupplier(id, request, acceptLanguage);
    }

    @GetMapping("/purchase-orders")
    @PreAuthorize("hasAuthority('erp:manage')")
    public List<PurchaseOrderResponse> listPurchaseOrders(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return erpService.listPurchaseOrders(acceptLanguage);
    }

    @PostMapping("/purchase-orders")
    @PreAuthorize("hasAuthority('erp:manage')")
    public ResponseEntity<PurchaseOrderResponse> createPurchaseOrder(
            @Valid @RequestBody CreatePurchaseOrderRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(erpService.createPurchaseOrder(request, acceptLanguage));
    }

    @PatchMapping("/purchase-orders/{id}/status")
    @PreAuthorize("hasAuthority('erp:manage')")
    public PurchaseOrderResponse updatePurchaseOrderStatus(
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdatePurchaseOrderStatusRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return erpService.updatePurchaseOrderStatus(id, request.status(), acceptLanguage);
    }
}