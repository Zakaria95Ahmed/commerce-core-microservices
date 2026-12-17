package com.ecommerce.erp.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "supplier", schema = "erp")
public class Supplier {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    @Column(name = "name_ar", nullable = false, length = 160)
    private String nameAr;

    @Column(name = "name_en", length = 160)
    private String nameEn;

    @Column(name = "contact_name", length = 160)
    private String contactName;

    @Column(name = "phone", length = 40)
    private String phone;

    @Column(name = "email", length = 180)
    private String email;

    @Column(name = "address", length = 400)
    private String address;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Supplier() {
        // Required by JPA
    }

    private Supplier(
            UUID id,
            String code,
            String nameAr,
            String nameEn,
            String contactName,
            String phone,
            String email,
            String address,
            Instant now
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.code = requireNonBlank(code, "code").toUpperCase(Locale.ROOT);
        this.createdAt = Objects.requireNonNull(now, "createdAt is required");
        update(nameAr, nameEn, contactName, phone, email, address, true, now);
    }

    public static Supplier create(
            String code,
            String nameAr,
            String nameEn,
            String contactName,
            String phone,
            String email,
            String address,
            Instant now
    ) {
        return new Supplier(UUID.randomUUID(), code, nameAr, nameEn, contactName, phone, email, address, now);
    }

    public void update(
            String nameAr,
            String nameEn,
            String contactName,
            String phone,
            String email,
            String address,
            boolean active,
            Instant now
    ) {
        this.nameAr = requireNonBlank(nameAr, "nameAr");
        this.nameEn = trimOrNull(nameEn);
        this.contactName = trimOrNull(contactName);
        this.phone = trimOrNull(phone);
        this.email = trimOrNull(email);
        this.address = trimOrNull(address);
        this.active = active;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public String resolveName(String locale) {
        if ("en".equalsIgnoreCase(locale) && nameEn != null && !nameEn.isBlank()) {
            return nameEn;
        }
        return nameAr;
    }

    public UUID getId() { return id; }
    public String getCode() { return code; }
    public String getNameAr() { return nameAr; }
    public String getNameEn() { return nameEn; }
    public String getContactName() { return contactName; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public String getAddress() { return address; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }

    private static String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}