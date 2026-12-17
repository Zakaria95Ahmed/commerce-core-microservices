package com.ecommerce.ordering.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "shipping_carrier", schema = "ordering")
public class ShippingCarrier {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "code", nullable = false, unique = true, length = 40)
    private String code;

    @Column(name = "name_ar", nullable = false, length = 120)
    private String nameAr;

    @Column(name = "name_en", length = 120)
    private String nameEn;

    @Column(name = "tracking_url_template", length = 500)
    private String trackingUrlTemplate;

    @Column(name = "contact_phone", length = 40)
    private String contactPhone;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ShippingCarrier() {
    }

    private ShippingCarrier(
            UUID id,
            String code,
            String nameAr,
            String nameEn,
            String trackingUrlTemplate,
            String contactPhone,
            boolean active,
            Instant now
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.createdAt = Objects.requireNonNull(now, "createdAt is required");
        update(code, nameAr, nameEn, trackingUrlTemplate, contactPhone, active, now);
    }

    public static ShippingCarrier create(
            String code,
            String nameAr,
            String nameEn,
            String trackingUrlTemplate,
            String contactPhone,
            boolean active,
            Instant now
    ) {
        return new ShippingCarrier(UUID.randomUUID(), code, nameAr, nameEn, trackingUrlTemplate, contactPhone, active, now);
    }

    public void update(
            String code,
            String nameAr,
            String nameEn,
            String trackingUrlTemplate,
            String contactPhone,
            boolean active,
            Instant now
    ) {
        this.code = requireNonBlank(code, "code").toUpperCase(Locale.ROOT).replaceAll("\\s+", "_");
        this.nameAr = requireNonBlank(nameAr, "nameAr");
        this.nameEn = (nameEn == null || nameEn.isBlank()) ? null : nameEn.trim();
        this.trackingUrlTemplate = (trackingUrlTemplate == null || trackingUrlTemplate.isBlank()) ? null : trackingUrlTemplate.trim();
        this.contactPhone = (contactPhone == null || contactPhone.isBlank()) ? null : contactPhone.trim();
        this.active = active;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public String resolveName(String locale) {
        if ("en".equalsIgnoreCase(locale) && nameEn != null && !nameEn.isBlank()) {
            return nameEn;
        }
        return nameAr;
    }

    public String buildTrackingUrl(String trackingNumber) {
        if (trackingUrlTemplate == null || trackingUrlTemplate.isBlank() || trackingNumber == null || trackingNumber.isBlank()) {
            return null;
        }
        String encoded = URLEncoder.encode(trackingNumber.trim(), StandardCharsets.UTF_8);
        return trackingUrlTemplate.contains("{trackingNumber}")
                ? trackingUrlTemplate.replace("{trackingNumber}", encoded)
                : trackingUrlTemplate + encoded;
    }

    public UUID getId() { return id; }
    public String getCode() { return code; }
    public String getNameAr() { return nameAr; }
    public String getNameEn() { return nameEn; }
    public String getTrackingUrlTemplate() { return trackingUrlTemplate; }
    public String getContactPhone() { return contactPhone; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    private static String requireNonBlank(String val, String field) {
        if (val == null || val.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return val.trim();
    }
}