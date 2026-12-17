package com.ecommerce.identity.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class IdentityAdminDtos {

    private IdentityAdminDtos() {
    }

    public record PermissionSummaryResponse(
            Long id,
            String code,
            String descriptionAr,
            String descriptionEn
    ) {
    }

    public record UserPermissionOverrideResponse(
            UUID id,
            String permissionCode,
            String descriptionAr,
            String descriptionEn,
            String effect,
            String reason,
            Instant createdAt
    ) {
    }

    public record UpsertPermissionOverrideRequest(
            @NotBlank @Size(max = 100) String permissionCode,
            @NotBlank @Size(max = 16) String effect,
            @Size(max = 255) String reason
    ) {
    }

    public record RoleSummaryResponse(
            Long id,
            String code,
            String nameAr,
            String nameEn,
            List<String> permissions
    ) {
    }

    public record AdminUserResponse(
            UUID id,
            String username,
            String email,
            String fullName,
            String preferredLocale,
            boolean active,
            boolean locked,
            List<String> roles,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record CreateUserRequest(
            @NotBlank @Size(min = 3, max = 80) String username,
            @NotBlank @Email @Size(max = 180) String email,
            @NotBlank @Size(max = 160) String fullName,
            @NotBlank @Size(min = 8, max = 128) String password,
            @NotEmpty List<String> roleCodes
    ) {
    }

    public record UpdateUserStatusRequest(boolean active) {
    }

    public record UpdateUserRolesRequest(@NotEmpty List<String> roleCodes) {
    }
}