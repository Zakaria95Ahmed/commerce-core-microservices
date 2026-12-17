package com.ecommerce.customer.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Entity
@Table(name = "crm_contact", schema = "customer")
public class CrmContact {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "email", nullable = false, unique = true, length = 180)
    private String email;

    @Column(name = "full_name", length = 160)
    private String fullName;

    @Column(name = "phone", length = 40)
    private String phone;

    @Column(name = "city", length = 120)
    private String city;

    @Column(name = "tags", length = 500)
    private String tags;

    @Column(name = "lifecycle_stage", nullable = false, length = 30)
    private String lifecycleStage;

    @Column(name = "marketing_opt_in", nullable = false)
    private boolean marketingOptIn;

    @Column(name = "acquisition_source", nullable = false, length = 40)
    private String acquisitionSource;

    @Column(name = "assigned_owner", length = 80)
    private String assignedOwner;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CrmContact() {
        // Required by JPA
    }

    private CrmContact(
            UUID id,
            String email,
            String fullName,
            String phone,
            String city,
            List<String> tags,
            String lifecycleStage,
            boolean marketingOptIn,
            String acquisitionSource,
            String assignedOwner,
            Instant now
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("email must not be blank");
        }
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.createdAt = Objects.requireNonNull(now, "createdAt is required");
        update(fullName, phone, city, tags, lifecycleStage, marketingOptIn, acquisitionSource, assignedOwner, now);
    }

    public static CrmContact create(
            String email,
            String fullName,
            String phone,
            String city,
            List<String> tags,
            String lifecycleStage,
            boolean marketingOptIn,
            String acquisitionSource,
            String assignedOwner,
            Instant now
    ) {
        return new CrmContact(
                UUID.randomUUID(), email, fullName, phone, city, tags,
                lifecycleStage, marketingOptIn, acquisitionSource, assignedOwner, now
        );
    }

    public void update(
            String fullName,
            String phone,
            String city,
            List<String> tagList,
            String lifecycleStage,
            boolean marketingOptIn,
            String acquisitionSource,
            String assignedOwner,
            Instant now
    ) {
        this.fullName = trimOrNull(fullName);
        this.phone = trimOrNull(phone);
        this.city = trimOrNull(city);
        this.tags = serializeTags(tagList);
        this.lifecycleStage = normalizeStage(lifecycleStage);
        this.marketingOptIn = marketingOptIn;
        this.acquisitionSource = (acquisitionSource == null || acquisitionSource.isBlank())
                ? "STOREFRONT"
                : acquisitionSource.trim().toUpperCase(Locale.ROOT);
        this.assignedOwner = trimOrNull(assignedOwner);
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public List<String> tagList() {
        if (tags == null || tags.isBlank()) {
            return List.of();
        }
        return Arrays.stream(tags.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .distinct()
                .toList();
    }

    private static String serializeTags(List<String> tagList) {
        if (tagList == null || tagList.isEmpty()) {
            return null;
        }
        String joined = tagList.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .distinct()
                .collect(Collectors.joining(","));
        return joined.isBlank() ? null : (joined.length() > 500 ? joined.substring(0, 500) : joined);
    }

    private static String normalizeStage(String stage) {
        if (stage == null || stage.isBlank()) {
            return "AUTO";
        }
        String upper = stage.trim().toUpperCase(Locale.ROOT);
        return switch (upper) {
            case "AUTO", "LEAD", "NEW", "REGULAR", "LOYAL", "VIP", "AT_RISK", "WINBACK" -> upper;
            default -> "AUTO";
        };
    }

    private static String trimOrNull(String v) {
        return (v == null || v.isBlank()) ? null : v.trim();
    }

    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getPhone() { return phone; }
    public String getCity() { return city; }
    public String getTags() { return tags; }
    public String getLifecycleStage() { return lifecycleStage; }
    public boolean isMarketingOptIn() { return marketingOptIn; }
    public String getAcquisitionSource() { return acquisitionSource; }
    public String getAssignedOwner() { return assignedOwner; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}