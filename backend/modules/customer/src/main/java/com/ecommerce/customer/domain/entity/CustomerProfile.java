package com.ecommerce.customer.domain.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "customer_profile", schema = "customer")
public class CustomerProfile {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false, unique = true, updatable = false)
    private UUID userId;

    @Column(name = "full_name", nullable = false, length = 160)
    private String fullName;

    @Column(name = "email", nullable = false, length = 180)
    private String email;

    @Column(name = "phone", length = 40)
    private String phone;

    @Column(name = "preferred_locale", nullable = false, length = 10)
    private String preferredLocale;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "customer", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<CustomerAddress> addresses = new LinkedHashSet<>();

    protected CustomerProfile() {
        // Required by JPA
    }

    private CustomerProfile(UUID id, UUID userId, String fullName, String email, String phone, String preferredLocale, Instant now) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.userId = Objects.requireNonNull(userId, "userId is required");
        this.createdAt = Objects.requireNonNull(now, "createdAt is required");
        update(fullName, email, phone, preferredLocale, now);
    }

    public static CustomerProfile create(UUID userId, String fullName, String email, String phone, String preferredLocale, Instant now) {
        return new CustomerProfile(UUID.randomUUID(), userId, fullName, email, phone, preferredLocale, now);
    }

    public void update(String fullName, String email, String phone, String preferredLocale, Instant now) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("fullName must not be blank");
        }
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("email must not be blank");
        }
        this.fullName = fullName.trim();
        this.email = email.trim().toLowerCase();
        this.phone = (phone == null || phone.isBlank()) ? null : phone.trim();
        this.preferredLocale = "en".equalsIgnoreCase(preferredLocale) ? "en" : "ar";
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public CustomerAddress addAddress(
            String label,
            String recipientName,
            String phone,
            String city,
            String streetAddress,
            String notes,
            boolean makeDefault,
            Instant now
    ) {
        boolean shouldBeDefault = makeDefault || this.addresses.isEmpty();
        if (shouldBeDefault) {
            for (CustomerAddress existing : this.addresses) {
                existing.setDefaultAddress(false, now);
            }
        }
        CustomerAddress address = CustomerAddress.create(
                this, label, recipientName, phone, city, streetAddress, notes, shouldBeDefault, now
        );
        this.addresses.add(address);
        this.updatedAt = now;
        return address;
    }

    public void markDefaultAddress(UUID addressId, Instant now) {
        boolean found = false;
        for (CustomerAddress addr : this.addresses) {
            boolean target = addr.getId().equals(addressId);
            if (target) {
                found = true;
            }
            addr.setDefaultAddress(target, now);
        }
        if (!found) {
            throw new IllegalArgumentException("Address not found");
        }
        this.updatedAt = now;
    }

    public boolean removeAddress(UUID addressId, Instant now) {
        boolean removed = this.addresses.removeIf(a -> a.getId().equals(addressId));
        if (removed) {
            this.updatedAt = now;
        }
        return removed;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getPreferredLocale() { return preferredLocale; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Set<CustomerAddress> getAddresses() { return Collections.unmodifiableSet(addresses); }
}