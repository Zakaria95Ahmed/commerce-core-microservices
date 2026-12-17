package com.ecommerce.identity.web.dto;

import java.util.List;
import java.util.UUID;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        UserProfile user
) {
    public record UserProfile(
            UUID id,
            String username,
            String email,
            String fullName,
            String preferredLocale,
            List<String> roles,
            List<String> permissions
    ) {
    }
}