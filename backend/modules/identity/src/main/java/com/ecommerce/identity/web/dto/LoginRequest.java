package com.ecommerce.identity.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "Username or email is required")
        @Size(max = 180)
        String identifier,

        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 128)
        String password
) {
}