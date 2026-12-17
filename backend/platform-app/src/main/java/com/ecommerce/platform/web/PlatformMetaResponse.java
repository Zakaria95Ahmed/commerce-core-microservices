package com.ecommerce.platform.web;

import java.time.Instant;
import java.util.List;

public record PlatformMetaResponse(
        String apiVersion,
        String defaultLocale,
        List<String> supportedLocales,
        String defaultCurrency,
        String timezone,
        Instant serverTimeUtc
) {
}