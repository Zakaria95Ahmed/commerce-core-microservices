package com.ecommerce.ordering.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ShippingDtos {

    private ShippingDtos() {
    }

    public record SaveShippingZoneRequest(
            @NotBlank @Size(max = 40) String code,
            @NotBlank @Size(max = 120) String nameAr,
            @Size(max = 120) String nameEn,
            @NotBlank String citiesCsv,
            @NotNull @DecimalMin("0.00") BigDecimal shippingFee,
            @DecimalMin("0.00") BigDecimal freeShippingThreshold,
            @Min(1) int estimatedDaysMin,
            @Min(1) int estimatedDaysMax,
            int sortOrder,
            boolean active
    ) {
    }

    public record SaveShippingCarrierRequest(
            @NotBlank @Size(max = 40) String code,
            @NotBlank @Size(max = 120) String nameAr,
            @Size(max = 120) String nameEn,
            @Size(max = 500) String trackingUrlTemplate,
            @Size(max = 40) String contactPhone,
            boolean active
    ) {
    }

    public record AssignOrderShipmentRequest(
            @Size(max = 40) String carrierCode,
            @Size(max = 160) String carrierName,
            @NotBlank @Size(max = 120) String trackingNumber,
            @Size(max = 500) String trackingUrl,
            @Size(max = 40) String estimatedDeliveryDays,
            boolean markDispatched,
            @Size(max = 500) String note
    ) {
    }

    public record ShippingZoneResponse(
            UUID id,
            String code,
            String name,
            String nameAr,
            String nameEn,
            String citiesCsv,
            List<String> cities,
            BigDecimal shippingFee,
            BigDecimal freeShippingThreshold,
            int estimatedDaysMin,
            int estimatedDaysMax,
            String estimatedDeliveryDays,
            int sortOrder,
            boolean active,
            Instant updatedAt
    ) {
    }

    public record ShippingCarrierResponse(
            UUID id,
            String code,
            String name,
            String nameAr,
            String nameEn,
            String trackingUrlTemplate,
            String contactPhone,
            boolean active,
            Instant updatedAt
    ) {
    }

    public record ShippingQuoteResponse(
            String city,
            boolean matchedZone,
            String zoneCode,
            String zoneName,
            BigDecimal baseFee,
            BigDecimal shippingFee,
            BigDecimal freeShippingThreshold,
            boolean freeShippingApplied,
            String estimatedDeliveryDays
    ) {
    }
}