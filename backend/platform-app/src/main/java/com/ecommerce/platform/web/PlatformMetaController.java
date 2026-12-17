package com.ecommerce.platform.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/v1/system")
@Tag(name = "System", description = "Platform store metadata and runtime configuration")
public class PlatformMetaController {

    private final String defaultLocale;
    private final List<String> supportedLocales;
    private final String defaultCurrency;
    private final String timezone;

    public PlatformMetaController(
            @Value("${app.store.default-locale:ar}") String defaultLocale,
            @Value("${app.store.supported-locales:ar,en}") String supportedLocalesCsv,
            @Value("${app.store.default-currency:EGP}") String defaultCurrency,
            @Value("${app.store.timezone:Africa/Cairo}") String timezone
    ) {
        this.defaultLocale = defaultLocale;
        this.supportedLocales = Arrays.stream(supportedLocalesCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        this.defaultCurrency = defaultCurrency;
        this.timezone = timezone;
    }

    @GetMapping("/meta")
    @Operation(summary = "Get store public metadata", operationId = "getPlatformMeta")
    public PlatformMetaResponse getMeta() {
        return new PlatformMetaResponse(
                "v1",
                defaultLocale,
                supportedLocales,
                defaultCurrency,
                timezone,
                Instant.now()
        );
    }
}