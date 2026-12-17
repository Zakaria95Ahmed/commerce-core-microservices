package com.ecommerce.settings.web;

import com.ecommerce.settings.application.StoreSettingsService;
import com.ecommerce.settings.web.dto.StoreSettingsDtos.StoreSettingsResponse;
import com.ecommerce.settings.web.dto.StoreSettingsDtos.UpdateStoreSettingsRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StoreSettingsController {

    private final StoreSettingsService settingsService;

    public StoreSettingsController(StoreSettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping("/api/v1/settings/public")
    public StoreSettingsResponse getPublicSettings(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return settingsService.getSettings(acceptLanguage);
    }

    @GetMapping("/api/v1/admin/settings")
    @PreAuthorize("hasAuthority('settings:manage')")
    public StoreSettingsResponse getAdminSettings(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return settingsService.getSettings(acceptLanguage);
    }

    @PutMapping("/api/v1/admin/settings")
    @PreAuthorize("hasAuthority('settings:manage')")
    public StoreSettingsResponse updateAdminSettings(
            @Valid @RequestBody UpdateStoreSettingsRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return settingsService.updateSettings(request, acceptLanguage);
    }
}