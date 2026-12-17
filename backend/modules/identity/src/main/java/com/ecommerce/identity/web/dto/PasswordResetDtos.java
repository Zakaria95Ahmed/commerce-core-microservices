package com.ecommerce.identity.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class PasswordResetDtos {

    private PasswordResetDtos() {
    }

    public record ForgotPasswordRequest(
            @NotBlank @Email @Size(max = 180) String email
    ) {
    }

    public record ResetPasswordRequest(
            @NotBlank @Size(min = 16, max = 256) String token,
            @NotBlank @Size(min = 8, max = 128) String newPassword,
            @NotBlank @Size(min = 8, max = 128) String confirmPassword
    ) {
    }

    public record PasswordResetMessageResponse(
            String status,
            String message
    ) {
    }
}