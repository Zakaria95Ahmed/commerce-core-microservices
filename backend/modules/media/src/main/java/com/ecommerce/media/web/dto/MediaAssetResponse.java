package com.ecommerce.media.web.dto;

import java.time.Instant;
import java.util.UUID;

public record MediaAssetResponse(
        UUID id,
        String originalFilename,
        String storedFilename,
        String publicUrl,
        String mimeType,
        String mediaKind,
        long sizeBytes,
        String altTextAr,
        String altTextEn,
        int referenceCount,
        Instant createdAt
) {
}