package com.ecommerce.customer.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class CustomerDtos {

    private CustomerDtos() {
    }

    public record UpdateCustomerProfileRequest(
            @NotBlank @Size(max = 160) String fullName,
            @NotBlank @Email @Size(max = 180) String email,
            @Size(max = 40) String phone,
            @NotBlank String preferredLocale
    ) {
    }

    public record SaveAddressRequest(
            @NotBlank @Size(max = 60) String label,
            @NotBlank @Size(max = 160) String recipientName,
            @NotBlank @Size(max = 40) String phone,
            @NotBlank @Size(max = 120) String city,
            @NotBlank @Size(max = 500) String streetAddress,
            @Size(max = 500) String notes,
            boolean defaultAddress
    ) {
    }

    public record CustomerAddressResponse(
            UUID id,
            String label,
            String recipientName,
            String phone,
            String city,
            String streetAddress,
            String notes,
            boolean defaultAddress
    ) {
    }

    public record CustomerProfileResponse(
            UUID id,
            UUID userId,
            String fullName,
            String email,
            String phone,
            String preferredLocale,
            List<CustomerAddressResponse> addresses,
            Instant updatedAt
    ) {
    }
}