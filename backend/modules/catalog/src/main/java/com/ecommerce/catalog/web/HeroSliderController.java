package com.ecommerce.catalog.web;

import com.ecommerce.catalog.application.HeroSliderService;
import com.ecommerce.catalog.web.dto.HeroSliderDtos.HeroSliderResponse;
import com.ecommerce.catalog.web.dto.HeroSliderDtos.SaveHeroSliderRequest;
import com.ecommerce.catalog.web.dto.HeroSliderDtos.ToggleSliderStatusRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class HeroSliderController {

    private final HeroSliderService sliderService;

    public HeroSliderController(HeroSliderService sliderService) {
        this.sliderService = sliderService;
    }

    @GetMapping("/api/v1/catalog/sliders")
    public List<HeroSliderResponse> listPublicSliders(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return sliderService.listPublicSliders(acceptLanguage);
    }

    @GetMapping("/api/v1/admin/catalog/sliders")
    @PreAuthorize("hasAuthority('product:read')")
    public List<HeroSliderResponse> listAdminSliders(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return sliderService.listAdminSliders(acceptLanguage);
    }

    @PostMapping("/api/v1/admin/catalog/sliders")
    @PreAuthorize("hasAnyAuthority('product:flag:manage', 'product:create', 'product:update')")
    public ResponseEntity<HeroSliderResponse> createSlider(
            @Valid @RequestBody SaveHeroSliderRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(sliderService.createSlider(request, acceptLanguage));
    }

    @PutMapping("/api/v1/admin/catalog/sliders/{id}")
    @PreAuthorize("hasAnyAuthority('product:flag:manage', 'product:update')")
    public HeroSliderResponse updateSlider(
            @PathVariable("id") UUID id,
            @Valid @RequestBody SaveHeroSliderRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return sliderService.updateSlider(id, request, acceptLanguage);
    }

    @PatchMapping("/api/v1/admin/catalog/sliders/{id}/status")
    @PreAuthorize("hasAnyAuthority('product:flag:manage', 'product:update')")
    public HeroSliderResponse updateStatus(
            @PathVariable("id") UUID id,
            @RequestBody ToggleSliderStatusRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return sliderService.updateStatus(id, request.active(), acceptLanguage);
    }

    @DeleteMapping("/api/v1/admin/catalog/sliders/{id}")
    @PreAuthorize("hasAnyAuthority('product:flag:manage', 'product:delete:soft')")
    public ResponseEntity<Void> deleteSlider(@PathVariable("id") UUID id) {
        sliderService.deleteSlider(id);
        return ResponseEntity.noContent().build();
    }
}