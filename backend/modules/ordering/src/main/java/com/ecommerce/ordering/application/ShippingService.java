package com.ecommerce.ordering.application;

import com.ecommerce.ordering.api.OrderIntegrationPorts.OrderPricingConfigPort;
import com.ecommerce.ordering.api.OrderIntegrationPorts.OrderPricingConfigPort.PricingRules;
import com.ecommerce.ordering.domain.entity.ShippingCarrier;
import com.ecommerce.ordering.domain.entity.ShippingZone;
import com.ecommerce.ordering.infrastructure.persistence.ShippingCarrierRepository;
import com.ecommerce.ordering.infrastructure.persistence.ShippingZoneRepository;
import com.ecommerce.ordering.web.dto.ShippingDtos.SaveShippingCarrierRequest;
import com.ecommerce.ordering.web.dto.ShippingDtos.SaveShippingZoneRequest;
import com.ecommerce.ordering.web.dto.ShippingDtos.ShippingCarrierResponse;
import com.ecommerce.ordering.web.dto.ShippingDtos.ShippingQuoteResponse;
import com.ecommerce.ordering.web.dto.ShippingDtos.ShippingZoneResponse;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ShippingService {

    private final ShippingZoneRepository zoneRepository;
    private final ShippingCarrierRepository carrierRepository;
    private final OrderPricingConfigPort pricingConfigPort;

    public ShippingService(
            ShippingZoneRepository zoneRepository,
            ShippingCarrierRepository carrierRepository,
            OrderPricingConfigPort pricingConfigPort
    ) {
        this.zoneRepository = zoneRepository;
        this.carrierRepository = carrierRepository;
        this.pricingConfigPort = pricingConfigPort;
    }

    public List<ShippingZoneResponse> listPublicZones(String acceptLanguage) {
        String loc = normalizeLocale(acceptLanguage);
        return zoneRepository.findAllByActiveTrueOrderBySortOrderAscNameArAsc().stream()
                .map(z -> toZoneResponse(z, loc))
                .toList();
    }

    public List<ShippingZoneResponse> listAdminZones(String acceptLanguage) {
        String loc = normalizeLocale(acceptLanguage);
        return zoneRepository.findAllByOrderBySortOrderAscNameArAsc().stream()
                .map(z -> toZoneResponse(z, loc))
                .toList();
    }

    public List<ShippingCarrierResponse> listAdminCarriers(String acceptLanguage) {
        String loc = normalizeLocale(acceptLanguage);
        return carrierRepository.findAllByOrderByNameArAsc().stream()
                .map(c -> toCarrierResponse(c, loc))
                .toList();
    }

    public Optional<ShippingCarrier> findCarrierByCode(String code) {
        if (code == null || code.isBlank()) return Optional.empty();
        return carrierRepository.findByCodeIgnoreCase(code.trim());
    }

    public ShippingQuoteResponse quoteShipping(String city, BigDecimal subtotal, String acceptLanguage) {
        PricingRules rules = pricingConfigPort.getPricingRules();
        return resolveQuote(city, subtotal == null ? BigDecimal.ZERO : subtotal, rules, normalizeLocale(acceptLanguage));
    }

    public ShippingQuoteResponse resolveQuote(
            String city,
            BigDecimal discountedSubtotal,
            PricingRules fallbackRules,
            String locale
    ) {
        BigDecimal safeSubtotal = discountedSubtotal == null ? BigDecimal.ZERO : discountedSubtotal.max(BigDecimal.ZERO);
        ShippingZone matched = zoneRepository.findAllByActiveTrueOrderBySortOrderAscNameArAsc().stream()
                .filter(z -> z.matchesCity(city))
                .findFirst()
                .orElse(null);

        if (matched != null) {
            BigDecimal baseFee = matched.getShippingFee().setScale(4, RoundingMode.HALF_UP);
            BigDecimal threshold = matched.getFreeShippingThreshold() != null
                    ? matched.getFreeShippingThreshold().setScale(4, RoundingMode.HALF_UP)
                    : fallbackRules.freeShippingThreshold().setScale(4, RoundingMode.HALF_UP);
            boolean freeApplied = safeSubtotal.compareTo(BigDecimal.ZERO) > 0
                    && threshold.compareTo(BigDecimal.ZERO) > 0
                    && safeSubtotal.compareTo(threshold) >= 0;
            BigDecimal finalFee = freeApplied ? BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP) : baseFee;
            return new ShippingQuoteResponse(
                    city == null ? "" : city.trim(),
                    true,
                    matched.getCode(),
                    matched.resolveName(locale),
                    baseFee,
                    finalFee,
                    threshold,
                    freeApplied,
                    matched.estimatedDeliveryRange()
            );
        }

        BigDecimal baseFee = fallbackRules.flatShippingFee().setScale(4, RoundingMode.HALF_UP);
        BigDecimal threshold = fallbackRules.freeShippingThreshold().setScale(4, RoundingMode.HALF_UP);
        boolean freeApplied = safeSubtotal.compareTo(BigDecimal.ZERO) > 0
                && threshold.compareTo(BigDecimal.ZERO) > 0
                && safeSubtotal.compareTo(threshold) >= 0;
        BigDecimal finalFee = freeApplied ? BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP) : baseFee;

        return new ShippingQuoteResponse(
                city == null ? "" : city.trim(),
                false,
                null,
                null,
                baseFee,
                finalFee,
                threshold,
                freeApplied,
                "2-4"
        );
    }

    @Transactional
    public ShippingZoneResponse createZone(SaveShippingZoneRequest req, String acceptLanguage) {
        String code = req.code().trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", "_");
        if (zoneRepository.existsByCodeIgnoreCase(code)) {
            throw new DomainException(HttpStatus.CONFLICT, "SHIPPING_ZONE_CODE_EXISTS", "Shipping zone code already exists");
        }
        ShippingZone saved = zoneRepository.save(ShippingZone.create(
                code, req.nameAr(), req.nameEn(), req.citiesCsv(), req.shippingFee(),
                req.freeShippingThreshold(), req.estimatedDaysMin(), req.estimatedDaysMax(),
                req.sortOrder(), req.active(), Instant.now()
        ));
        return toZoneResponse(saved, normalizeLocale(acceptLanguage));
    }

    @Transactional
    public ShippingZoneResponse updateZone(UUID id, SaveShippingZoneRequest req, String acceptLanguage) {
        ShippingZone zone = zoneRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "SHIPPING_ZONE_NOT_FOUND", "Shipping zone not found"));
        String code = req.code().trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", "_");
        if (zoneRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new DomainException(HttpStatus.CONFLICT, "SHIPPING_ZONE_CODE_EXISTS", "Shipping zone code already exists");
        }
        zone.update(
                code, req.nameAr(), req.nameEn(), req.citiesCsv(), req.shippingFee(),
                req.freeShippingThreshold(), req.estimatedDaysMin(), req.estimatedDaysMax(),
                req.sortOrder(), req.active(), Instant.now()
        );
        return toZoneResponse(zoneRepository.save(zone), normalizeLocale(acceptLanguage));
    }

    @Transactional
    public void deleteZone(UUID id) {
        if (!zoneRepository.existsById(id)) {
            throw new DomainException(HttpStatus.NOT_FOUND, "SHIPPING_ZONE_NOT_FOUND", "Shipping zone not found");
        }
        zoneRepository.deleteById(id);
    }

    @Transactional
    public ShippingCarrierResponse createCarrier(SaveShippingCarrierRequest req, String acceptLanguage) {
        String code = req.code().trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", "_");
        if (carrierRepository.existsByCodeIgnoreCase(code)) {
            throw new DomainException(HttpStatus.CONFLICT, "SHIPPING_CARRIER_CODE_EXISTS", "Shipping carrier code already exists");
        }
        ShippingCarrier saved = carrierRepository.save(ShippingCarrier.create(
                code, req.nameAr(), req.nameEn(), req.trackingUrlTemplate(), req.contactPhone(), req.active(), Instant.now()
        ));
        return toCarrierResponse(saved, normalizeLocale(acceptLanguage));
    }

    @Transactional
    public ShippingCarrierResponse updateCarrier(UUID id, SaveShippingCarrierRequest req, String acceptLanguage) {
        ShippingCarrier carrier = carrierRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "SHIPPING_CARRIER_NOT_FOUND", "Shipping carrier not found"));
        String code = req.code().trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", "_");
        if (carrierRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new DomainException(HttpStatus.CONFLICT, "SHIPPING_CARRIER_CODE_EXISTS", "Shipping carrier code already exists");
        }
        carrier.update(code, req.nameAr(), req.nameEn(), req.trackingUrlTemplate(), req.contactPhone(), req.active(), Instant.now());
        return toCarrierResponse(carrierRepository.save(carrier), normalizeLocale(acceptLanguage));
    }

    @Transactional
    public void deleteCarrier(UUID id) {
        if (!carrierRepository.existsById(id)) {
            throw new DomainException(HttpStatus.NOT_FOUND, "SHIPPING_CARRIER_NOT_FOUND", "Shipping carrier not found");
        }
        carrierRepository.deleteById(id);
    }

    private static ShippingZoneResponse toZoneResponse(ShippingZone z, String locale) {
        return new ShippingZoneResponse(
                z.getId(), z.getCode(), z.resolveName(locale), z.getNameAr(), z.getNameEn(),
                z.getCitiesCsv(), z.parsedCities(), z.getShippingFee(), z.getFreeShippingThreshold(),
                z.getEstimatedDaysMin(), z.getEstimatedDaysMax(), z.estimatedDeliveryRange(),
                z.getSortOrder(), z.isActive(), z.getUpdatedAt()
        );
    }

    private static ShippingCarrierResponse toCarrierResponse(ShippingCarrier c, String locale) {
        return new ShippingCarrierResponse(
                c.getId(), c.getCode(), c.resolveName(locale), c.getNameAr(), c.getNameEn(),
                c.getTrackingUrlTemplate(), c.getContactPhone(), c.isActive(), c.getUpdatedAt()
        );
    }

    private static String normalizeLocale(String acceptLanguage) {
        if (acceptLanguage == null || acceptLanguage.isBlank()) return "ar";
        return acceptLanguage.split(",")[0].trim().toLowerCase(Locale.ROOT).startsWith("en") ? "en" : "ar";
    }
}