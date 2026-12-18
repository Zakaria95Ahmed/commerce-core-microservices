package com.ecommerce.catalog.application;

import com.ecommerce.catalog.domain.entity.HeroSlider;
import com.ecommerce.catalog.infrastructure.persistence.HeroSliderRepository;
import com.ecommerce.catalog.web.dto.HeroSliderDtos.HeroSliderResponse;
import com.ecommerce.catalog.web.dto.HeroSliderDtos.SaveHeroSliderRequest;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class HeroSliderService {

    private final HeroSliderRepository sliderRepository;

    public HeroSliderService(HeroSliderRepository sliderRepository) {
        this.sliderRepository = sliderRepository;
    }

    public List<HeroSliderResponse> listPublicSliders(String acceptLanguage) {
        String locale = CatalogService.normalizeLocale(acceptLanguage);
        return sliderRepository.findAllByActiveTrueOrderBySortOrderAscCreatedAtDesc().stream()
                .map(s -> toResponse(s, locale))
                .toList();
    }

    public List<HeroSliderResponse> listAdminSliders(String acceptLanguage) {
        String locale = CatalogService.normalizeLocale(acceptLanguage);
        return sliderRepository.findAllByOrderBySortOrderAscCreatedAtDesc().stream()
                .map(s -> toResponse(s, locale))
                .toList();
    }

    @Transactional
    public HeroSliderResponse createSlider(SaveHeroSliderRequest req, String acceptLanguage) {
        HeroSlider saved = sliderRepository.save(HeroSlider.create(
                req.badgeAr(), req.badgeEn(),
                req.titleAr(), req.titleEn(),
                req.subtitleAr(), req.subtitleEn(),
                req.ctaLabelAr(), req.ctaLabelEn(),
                req.ctaUrl(), req.imageUrl(), req.backgroundColor(),
                req.sortOrder(), req.active(), Instant.now()
        ));
        return toResponse(saved, CatalogService.normalizeLocale(acceptLanguage));
    }

    @Transactional
    public HeroSliderResponse updateSlider(UUID id, SaveHeroSliderRequest req, String acceptLanguage) {
        HeroSlider slider = sliderRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "SLIDER_NOT_FOUND", "Hero slider not found"));
        slider.update(
                req.badgeAr(), req.badgeEn(),
                req.titleAr(), req.titleEn(),
                req.subtitleAr(), req.subtitleEn(),
                req.ctaLabelAr(), req.ctaLabelEn(),
                req.ctaUrl(), req.imageUrl(), req.backgroundColor(),
                req.sortOrder(), req.active(), Instant.now()
        );
        return toResponse(sliderRepository.save(slider), CatalogService.normalizeLocale(acceptLanguage));
    }

    @Transactional
    public HeroSliderResponse updateStatus(UUID id, boolean active, String acceptLanguage) {
        HeroSlider slider = sliderRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "SLIDER_NOT_FOUND", "Hero slider not found"));
        slider.setActive(active, Instant.now());
        return toResponse(sliderRepository.save(slider), CatalogService.normalizeLocale(acceptLanguage));
    }

    @Transactional
    public void deleteSlider(UUID id) {
        if (!sliderRepository.existsById(id)) {
            throw new DomainException(HttpStatus.NOT_FOUND, "SLIDER_NOT_FOUND", "Hero slider not found");
        }
        sliderRepository.deleteById(id);
    }

    private static HeroSliderResponse toResponse(HeroSlider s, String locale) {
        return new HeroSliderResponse(
                s.getId(),
                s.resolveBadge(locale),
                s.resolveTitle(locale),
                s.resolveSubtitle(locale),
                s.resolveCtaLabel(locale),
                s.getBadgeAr(),
                s.getBadgeEn(),
                s.getTitleAr(),
                s.getTitleEn(),
                s.getSubtitleAr(),
                s.getSubtitleEn(),
                s.getCtaLabelAr(),
                s.getCtaLabelEn(),
                s.getCtaUrl(),
                s.getImageUrl(),
                s.getBackgroundColor(),
                s.getSortOrder(),
                s.isActive(),
                s.getCreatedAt(),
                s.getUpdatedAt()
        );
    }
}