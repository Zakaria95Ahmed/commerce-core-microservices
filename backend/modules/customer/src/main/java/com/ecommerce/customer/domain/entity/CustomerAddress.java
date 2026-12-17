package com.ecommerce.customer.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "customer_address", schema = "customer")
public class CustomerAddress {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private CustomerProfile customer;

    @Column(name = "label", nullable = false, length = 60)
    private String label;

    @Column(name = "recipient_name", nullable = false, length = 160)
    private String recipientName;

    @Column(name = "phone", nullable = false, length = 40)
    private String phone;

    @Column(name = "city", nullable = false, length = 120)
    private String city;

    @Column(name = "street_address", nullable = false, length = 500)
    private String streetAddress;

    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "default_address", nullable = false)
    private boolean defaultAddress;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CustomerAddress() {
        // Required by JPA
    }

    private CustomerAddress(
            UUID id,
            CustomerProfile customer,
            String label,
            String recipientName,
            String phone,
            String city,
            String streetAddress,
            String notes,
            boolean defaultAddress,
            Instant now
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.customer = Objects.requireNonNull(customer, "customer is required");
        this.label = requireNonBlank(label, "label");
        this.recipientName = requireNonBlank(recipientName, "recipientName");
        this.phone = requireNonBlank(phone, "phone");
        this.city = requireNonBlank(city, "city");
        this.streetAddress = requireNonBlank(streetAddress, "streetAddress");
        this.notes = (notes == null || notes.isBlank()) ? null : notes.trim();
        this.defaultAddress = defaultAddress;
        this.createdAt = Objects.requireNonNull(now, "createdAt is required");
        this.updatedAt = now;
    }

    static CustomerAddress create(
            CustomerProfile customer,
            String label,
            String recipientName,
            String phone,
            String city,
            String streetAddress,
            String notes,
            boolean defaultAddress,
            Instant now
    ) {
        return new CustomerAddress(UUID.randomUUID(), customer, label, recipientName, phone, city, streetAddress, notes, defaultAddress, now);
    }

    void setDefaultAddress(boolean defaultAddress, Instant now) {
        this.defaultAddress = defaultAddress;
        this.updatedAt = now;
    }

    public UUID getId() { return id; }
    public CustomerProfile getCustomer() { return customer; }
    public String getLabel() { return label; }
    public String getRecipientName() { return recipientName; }
    public String getPhone() { return phone; }
    public String getCity() { return city; }
    public String getStreetAddress() { return streetAddress; }
    public String getNotes() { return notes; }
    public boolean isDefaultAddress() { return defaultAddress; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CustomerAddress that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}