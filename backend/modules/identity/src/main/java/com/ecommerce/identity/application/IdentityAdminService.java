package com.ecommerce.identity.application;

import com.ecommerce.identity.domain.entity.AppUser;
import com.ecommerce.identity.domain.entity.Permission;
import com.ecommerce.identity.domain.entity.Role;
import com.ecommerce.identity.domain.entity.UserPermissionOverride;
import com.ecommerce.identity.infrastructure.persistence.AppUserRepository;
import com.ecommerce.identity.infrastructure.persistence.PermissionRepository;
import com.ecommerce.identity.infrastructure.persistence.RefreshTokenRepository;
import com.ecommerce.identity.infrastructure.persistence.RoleRepository;
import com.ecommerce.identity.infrastructure.persistence.UserPermissionOverrideRepository;
import com.ecommerce.identity.web.dto.IdentityAdminDtos.AdminUserResponse;
import com.ecommerce.identity.web.dto.IdentityAdminDtos.CreateUserRequest;
import com.ecommerce.identity.web.dto.IdentityAdminDtos.PermissionSummaryResponse;
import com.ecommerce.identity.web.dto.IdentityAdminDtos.RoleSummaryResponse;
import com.ecommerce.identity.web.dto.IdentityAdminDtos.UpsertPermissionOverrideRequest;
import com.ecommerce.identity.web.dto.IdentityAdminDtos.UserPermissionOverrideResponse;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class IdentityAdminService {

    private final AppUserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PermissionRepository permissionRepository;
    private final UserPermissionOverrideRepository overrideRepository;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public IdentityAdminService(
            AppUserRepository userRepository,
            RoleRepository roleRepository,
            RefreshTokenRepository refreshTokenRepository,
            PermissionRepository permissionRepository,
            UserPermissionOverrideRepository overrideRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.permissionRepository = permissionRepository;
        this.overrideRepository = overrideRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public IdentityAdminService(
            AppUserRepository userRepository,
            RoleRepository roleRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder
    ) {
        this(userRepository, roleRepository, refreshTokenRepository, null, null, passwordEncoder);
    }

    public List<AdminUserResponse> listUsers() {
        Instant now = Instant.now();
        return userRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(u -> toUserResponse(u, now))
                .toList();
    }

    public List<RoleSummaryResponse> listRoles() {
        return roleRepository.findAllByOrderByIdAsc().stream()
                .map(r -> new RoleSummaryResponse(
                        r.getId(),
                        r.getCode(),
                        r.getNameAr(),
                        r.getNameEn(),
                        r.getPermissions().stream().map(Permission::getCode).sorted().toList()
                ))
                .toList();
    }

    public List<PermissionSummaryResponse> listPermissions() {
        if (permissionRepository == null) return List.of();
        return permissionRepository.findAllByOrderByCodeAsc().stream()
                .map(p -> new PermissionSummaryResponse(p.getId(), p.getCode(), p.getDescriptionAr(), p.getDescriptionEn()))
                .toList();
    }

    public List<UserPermissionOverrideResponse> listUserOverrides(UUID userId) {
        if (overrideRepository == null) return List.of();
        if (!userRepository.existsById(userId)) {
            throw new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found");
        }
        return overrideRepository.findAllByUserId(userId).stream()
                .map(IdentityAdminService::toOverrideResponse)
                .toList();
    }

    @Transactional
    public UserPermissionOverrideResponse upsertUserOverride(UUID userId, UpsertPermissionOverrideRequest req) {
        if (permissionRepository == null || overrideRepository == null) {
            throw new IllegalStateException("Override repositories unavailable");
        }
        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
        Permission permission = permissionRepository.findByCode(req.permissionCode().trim())
                .orElseThrow(() -> new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Invalid permission code"));

        UserPermissionOverride.Effect effect;
        try {
            effect = UserPermissionOverride.Effect.valueOf(req.effect().trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Effect must be ALLOW or DENY");
        }

        Instant now = Instant.now();
        UserPermissionOverride override = overrideRepository.findByUserIdAndPermissionId(userId, permission.getId())
                .map(existing -> {
                    existing.update(effect, req.reason());
                    return existing;
                })
                .orElseGet(() -> UserPermissionOverride.create(user, permission, effect, req.reason(), now));

        return toOverrideResponse(overrideRepository.save(override));
    }

    @Transactional
    public void deleteUserOverride(UUID userId, UUID overrideId) {
        if (overrideRepository == null) return;
        UserPermissionOverride override = overrideRepository.findById(overrideId)
                .filter(o -> o.getUser().getId().equals(userId))
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "OVERRIDE_NOT_FOUND", "Permission override not found"));
        overrideRepository.delete(override);
    }

    @Transactional
    public AdminUserResponse createUser(CreateUserRequest req) {
        if (userRepository.existsByUsernameIgnoreCase(req.username().trim())) {
            throw new DomainException(HttpStatus.CONFLICT, "USERNAME_EXISTS", "Username already exists");
        }
        if (userRepository.existsByEmailIgnoreCase(req.email().trim())) {
            throw new DomainException(HttpStatus.CONFLICT, "EMAIL_EXISTS", "Email already exists");
        }
        List<String> normalizedCodes = req.roleCodes().stream()
                .map(c -> c.trim().toUpperCase(Locale.ROOT))
                .distinct()
                .toList();
        List<Role> roles = roleRepository.findAllByCodeIn(normalizedCodes);
        if (roles.size() != normalizedCodes.size()) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "One or more role codes are invalid");
        }

        Instant now = Instant.now();
        AppUser user = AppUser.create(
                req.username(),
                req.email(),
                req.fullName(),
                passwordEncoder.encode(req.password()),
                "ar",
                now
        );
        for (Role role : roles) {
            user.assignRole(role);
        }
        return toUserResponse(userRepository.save(user), now);
    }

    @Transactional
    public AdminUserResponse updateUserStatus(UUID userId, boolean active) {
        UUID currentUserId = AuthenticatedUser.current().map(AuthenticatedUser::userId).orElse(null);
        if (!active && userId.equals(currentUserId)) {
            throw new DomainException(HttpStatus.CONFLICT, "SELF_DEACTIVATION_FORBIDDEN", "Cannot deactivate your own account");
        }
        AppUser user = userRepository.findWithRolesAndPermissionsById(userId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
        Instant now = Instant.now();
        if (active) {
            user.activate(now);
        } else {
            user.deactivate(now);
            refreshTokenRepository.revokeAllForUser(userId, now);
        }
        return toUserResponse(userRepository.save(user), now);
    }

    @Transactional
    public AdminUserResponse updateUserRoles(UUID userId, List<String> roleCodes) {
        List<String> normalizedCodes = roleCodes.stream()
                .map(c -> c.trim().toUpperCase(Locale.ROOT))
                .distinct()
                .toList();
        UUID currentUserId = AuthenticatedUser.current().map(AuthenticatedUser::userId).orElse(null);
        if (userId.equals(currentUserId) && !normalizedCodes.contains("SUPER_ADMIN")) {
            throw new DomainException(HttpStatus.CONFLICT, "SELF_ROLE_LOCKOUT", "Cannot remove SUPER_ADMIN from your own account");
        }
        List<Role> roles = roleRepository.findAllByCodeIn(normalizedCodes);
        if (roles.size() != normalizedCodes.size()) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "One or more role codes are invalid");
        }
        AppUser user = userRepository.findWithRolesAndPermissionsById(userId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
        Instant now = Instant.now();
        user.replaceRoles(roles, now);
        return toUserResponse(userRepository.save(user), now);
    }

    private static UserPermissionOverrideResponse toOverrideResponse(UserPermissionOverride o) {
        return new UserPermissionOverrideResponse(
                o.getId(),
                o.getPermission().getCode(),
                o.getPermission().getDescriptionAr(),
                o.getPermission().getDescriptionEn(),
                o.getEffect().name(),
                o.getReason(),
                o.getCreatedAt()
        );
    }

    private static AdminUserResponse toUserResponse(AppUser u, Instant now) {
        return new AdminUserResponse(
                u.getId(),
                u.getUsername(),
                u.getEmail(),
                u.getFullName(),
                u.getPreferredLocale(),
                u.isActive(),
                u.isLocked(now),
                u.getRoles().stream().map(Role::getCode).sorted().toList(),
                u.getCreatedAt(),
                u.getUpdatedAt()
        );
    }
}