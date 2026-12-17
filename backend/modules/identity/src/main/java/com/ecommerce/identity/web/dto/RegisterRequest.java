package com.ecommerce.identity.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 160)
        String fullName,

        @NotBlank(message = "Username is required")
        @Size(min = 3, max = 80)
        String username,

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        @Size(max = 180)
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 128)
        String password,

        @NotBlank(message = "Confirm password is required")
        @Size(min = 8, max = 128)
        String confirmPassword,

        @Size(max = 10)
        String preferredLocale
) {
}