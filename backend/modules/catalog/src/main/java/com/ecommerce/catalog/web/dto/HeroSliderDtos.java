package com.ecommerce.catalog.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class HeroSliderDtos {

    private HeroSliderDtos() {
    }

    public record SaveHeroSliderRequest(
            @Size(max = 120) String badgeAr,
            @Size(max = 120) String badgeEn,
            @NotBlank @Size(max = 200) String titleAr,
            @Size(max = 200) String titleEn,
            @Size(max = 500) String subtitleAr,
            @Size(max = 500) String subtitleEn,
            @Size(max = 80) String ctaLabelAr,
            @Size(max = 80) String ctaLabelEn,
            @Size(max = 300) String ctaUrl,
            @Size(max = 500) String imageUrl,
            @Size(max = 30) String backgroundColor,
            int sortOrder,
            boolean active
    ) {
    }

    public record ToggleSliderStatusRequest(boolean active) {
    }

    public record HeroSliderResponse(
            UUID id,
            String badge,
            String title,
            String subtitle,
            String ctaLabel,
            String badgeAr,
            String badgeEn,
            String titleAr,
            String titleEn,
            String subtitleAr,
            String subtitleEn,
            String ctaLabelAr,
            String ctaLabelEn,
            String ctaUrl,
            String imageUrl,
            String backgroundColor,
            int sortOrder,
            boolean active,
            Instant createdAt,
            Instant updatedAt
    ) {
    }
}