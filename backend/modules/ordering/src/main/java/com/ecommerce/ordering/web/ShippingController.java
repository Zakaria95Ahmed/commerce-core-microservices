package com.ecommerce.ordering.web;

import com.ecommerce.ordering.application.ShippingService;
import com.ecommerce.ordering.web.dto.ShippingDtos.SaveShippingCarrierRequest;
import com.ecommerce.ordering.web.dto.ShippingDtos.SaveShippingZoneRequest;
import com.ecommerce.ordering.web.dto.ShippingDtos.ShippingCarrierResponse;
import com.ecommerce.ordering.web.dto.ShippingDtos.ShippingQuoteResponse;
import com.ecommerce.ordering.web.dto.ShippingDtos.ShippingZoneResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
public class ShippingController {

    private final ShippingService shippingService;

    public ShippingController(ShippingService shippingService) {
        this.shippingService = shippingService;
    }

    // ---------- Public Storefront Shipping Endpoints ----------

    @GetMapping("/api/v1/shipping/zones")
    public List<ShippingZoneResponse> listPublicZones(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return shippingService.listPublicZones(acceptLanguage);
    }

    @GetMapping("/api/v1/shipping/quote")
    public ShippingQuoteResponse quoteShipping(
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "subtotal", defaultValue = "0") BigDecimal subtotal,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return shippingService.quoteShipping(city, subtotal, acceptLanguage);
    }

    // ---------- Admin Shipping Zones & Carriers ----------

    @GetMapping("/api/v1/admin/shipping/zones")
    @PreAuthorize("hasAnyAuthority('order:read', 'settings:manage')")
    public List<ShippingZoneResponse> listAdminZones(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return shippingService.listAdminZones(acceptLanguage);
    }

    @PostMapping("/api/v1/admin/shipping/zones")
    @PreAuthorize("hasAnyAuthority('settings:manage', 'order:status:update')")
    public ResponseEntity<ShippingZoneResponse> createZone(
            @Valid @RequestBody SaveShippingZoneRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(shippingService.createZone(request, acceptLanguage));
    }

    @PutMapping("/api/v1/admin/shipping/zones/{id}")
    @PreAuthorize("hasAnyAuthority('settings:manage', 'order:status:update')")
    public ShippingZoneResponse updateZone(
            @PathVariable("id") UUID id,
            @Valid @RequestBody SaveShippingZoneRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return shippingService.updateZone(id, request, acceptLanguage);
    }

    @DeleteMapping("/api/v1/admin/shipping/zones/{id}")
    @PreAuthorize("hasAnyAuthority('settings:manage', 'order:status:update')")
    public ResponseEntity<Void> deleteZone(@PathVariable("id") UUID id) {
        shippingService.deleteZone(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/admin/shipping/carriers")
    @PreAuthorize("hasAnyAuthority('order:read', 'settings:manage')")
    public List<ShippingCarrierResponse> listAdminCarriers(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return shippingService.listAdminCarriers(acceptLanguage);
    }

    @PostMapping("/api/v1/admin/shipping/carriers")
    @PreAuthorize("hasAnyAuthority('settings:manage', 'order:status:update')")
    public ResponseEntity<ShippingCarrierResponse> createCarrier(
            @Valid @RequestBody SaveShippingCarrierRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(shippingService.createCarrier(request, acceptLanguage));
    }

    @PutMapping("/api/v1/admin/shipping/carriers/{id}")
    @PreAuthorize("hasAnyAuthority('settings:manage', 'order:status:update')")
    public ShippingCarrierResponse updateCarrier(
            @PathVariable("id") UUID id,
            @Valid @RequestBody SaveShippingCarrierRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return shippingService.updateCarrier(id, request, acceptLanguage);
    }

    @DeleteMapping("/api/v1/admin/shipping/carriers/{id}")
    @PreAuthorize("hasAnyAuthority('settings:manage', 'order:status:update')")
    public ResponseEntity<Void> deleteCarrier(@PathVariable("id") UUID id) {
        shippingService.deleteCarrier(id);
        return ResponseEntity.noContent().build();
    }
}