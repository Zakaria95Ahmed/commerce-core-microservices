package com.ecommerce.identity.application;

import com.ecommerce.identity.api.IdentityNotificationPort;
import com.ecommerce.identity.domain.entity.AppUser;
import com.ecommerce.identity.domain.entity.PasswordResetToken;
import com.ecommerce.identity.domain.entity.RefreshToken;
import com.ecommerce.identity.domain.entity.Role;
import com.ecommerce.identity.domain.entity.UserPermissionOverride;
import com.ecommerce.identity.infrastructure.persistence.AppUserRepository;
import com.ecommerce.identity.infrastructure.persistence.PasswordResetTokenRepository;
import com.ecommerce.identity.infrastructure.persistence.RefreshTokenRepository;
import com.ecommerce.identity.infrastructure.persistence.RoleRepository;
import com.ecommerce.identity.infrastructure.persistence.UserPermissionOverrideRepository;
import com.ecommerce.identity.infrastructure.security.TokenService;
import com.ecommerce.identity.web.dto.AuthResponse;
import com.ecommerce.identity.web.dto.LoginRequest;
import com.ecommerce.identity.web.dto.PasswordResetDtos.ForgotPasswordRequest;
import com.ecommerce.identity.web.dto.PasswordResetDtos.ResetPasswordRequest;
import com.ecommerce.identity.web.dto.RegisterRequest;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final long LOCK_DURATION_MINUTES = 15;
    private static final long PASSWORD_RESET_TTL_MINUTES = 30;

    private final AppUserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserPermissionOverrideRepository overrideRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final ObjectProvider<IdentityNotificationPort> notificationPortProvider;

    @Autowired
    public AuthService(
            AppUserRepository userRepository,
            RoleRepository roleRepository,
            UserPermissionOverrideRepository overrideRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            PasswordEncoder passwordEncoder,
            TokenService tokenService,
            ObjectProvider<IdentityNotificationPort> notificationPortProvider
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.overrideRepository = overrideRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.notificationPortProvider = notificationPortProvider;
    }

    public AuthService(
            AppUserRepository userRepository,
            RoleRepository roleRepository,
            UserPermissionOverrideRepository overrideRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            TokenService tokenService
    ) {
        this(userRepository, roleRepository, overrideRepository, refreshTokenRepository, null, passwordEncoder, tokenService, null);
    }

    public record AuthSessionResult(AuthResponse response, String rawRefreshToken) {
    }

    @Transactional
    public AuthSessionResult register(RegisterRequest request, String userAgent, String ipAddress) {
        if (!request.password().equals(request.confirmPassword())) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "PASSWORD_MISMATCH", "Passwords do not match");
        }

        String cleanUsername = request.username().trim();
        String cleanEmail = request.email().trim();

        if (userRepository.existsByUsernameIgnoreCase(cleanUsername)) {
            throw new DomainException(HttpStatus.CONFLICT, "USERNAME_EXISTS", "Username already exists");
        }
        if (userRepository.existsByEmailIgnoreCase(cleanEmail)) {
            throw new DomainException(HttpStatus.CONFLICT, "EMAIL_EXISTS", "Email already exists");
        }

        Role customerRole = roleRepository.findByCode("CUSTOMER")
                .orElseThrow(() -> new IllegalStateException("Required role CUSTOMER is missing from DB"));

        Instant now = Instant.now();
        String locale = (request.preferredLocale() != null && request.preferredLocale().trim().equalsIgnoreCase("en"))
                ? "en"
                : "ar";

        AppUser user = AppUser.create(
                cleanUsername,
                cleanEmail,
                request.fullName().trim(),
                passwordEncoder.encode(request.password()),
                locale,
                now
        );
        user.assignRole(customerRole);
        AppUser saved = userRepository.save(user);

        return issueSession(saved, null, userAgent, ipAddress, now);
    }

    @Transactional
    public AuthSessionResult login(LoginRequest request, String userAgent, String ipAddress) {
        Instant now = Instant.now();
        AppUser user = userRepository.findWithRolesAndPermissionsByIdentifier(request.identifier().trim())
                .orElseThrow(() -> new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid credentials"));

        if (!user.isActive()) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Account is deactivated");
        }
        if (user.isLocked(now)) {
            throw new DomainException(HttpStatus.TOO_MANY_REQUESTS, "ACCOUNT_LOCKED", "Account is temporarily locked");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            user.recordFailedLogin(now, MAX_FAILED_ATTEMPTS, LOCK_DURATION_MINUTES);
            userRepository.save(user);
            throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid credentials");
        }

        user.recordSuccessfulLogin(now);
        userRepository.save(user);

        return issueSession(user, null, userAgent, ipAddress, now);
    }

    @Transactional
    public void requestPasswordReset(ForgotPasswordRequest request, String ipAddress) {
        if (passwordResetTokenRepository == null) {
            return;
        }
        String email = request.email().trim();
        Instant now = Instant.now();
        userRepository.findWithRolesAndPermissionsByIdentifier(email).ifPresent(user -> {
            if (!user.isActive()) {
                return;
            }
            passwordResetTokenRepository.invalidateActiveTokensForUser(user.getId(), now);
            String rawToken = tokenService.generateOpaqueRefreshToken();
            String tokenHash = tokenService.hashRefreshToken(rawToken);
            PasswordResetToken entity = PasswordResetToken.issue(
                    user,
                    tokenHash,
                    now.plus(PASSWORD_RESET_TTL_MINUTES, ChronoUnit.MINUTES),
                    now,
                    truncate(ipAddress, 64)
            );
            passwordResetTokenRepository.save(entity);
            IdentityNotificationPort notifier = notificationPortProvider == null ? null : notificationPortProvider.getIfAvailable();
            if (notifier != null) {
                notifier.notifyPasswordResetRequested(user.getEmail(), user.getFullName(), rawToken, user.getPreferredLocale());
            }
        });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "PASSWORD_MISMATCH", "Passwords do not match");
        }
        if (passwordResetTokenRepository == null) {
            throw new DomainException(HttpStatus.SERVICE_UNAVAILABLE, "UNEXPECTED_ERROR", "Password reset unavailable");
        }

        Instant now = Instant.now();
        String tokenHash = tokenService.hashRefreshToken(request.token().trim());
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new DomainException(HttpStatus.BAD_REQUEST, "INVALID_RESET_TOKEN", "Invalid or expired reset token"));

        if (resetToken.isUsed() || resetToken.isExpired(now)) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_RESET_TOKEN", "Invalid or expired reset token");
        }

        AppUser user = resetToken.getUser();
        if (!user.isActive()) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Account is deactivated");
        }

        user.changePasswordHash(passwordEncoder.encode(request.newPassword()), now);
        user.recordSuccessfulLogin(now);
        userRepository.save(user);

        resetToken.markUsed(now);
        passwordResetTokenRepository.save(resetToken);
        refreshTokenRepository.revokeAllForUser(user.getId(), now);
    }

    @Transactional
    public AuthSessionResult refresh(String rawRefreshToken, String userAgent, String ipAddress) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED", "Refresh token missing");
        }

        Instant now = Instant.now();
        String tokenHash = tokenService.hashRefreshToken(rawRefreshToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new DomainException(HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED", "Invalid refresh token"));

        if (existing.isRevoked()) {
            refreshTokenRepository.revokeFamily(existing.getFamilyId(), now);
            throw new DomainException(HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED", "Refresh token reuse detected");
        }

        if (existing.isExpired(now)) {
            existing.revoke(now);
            refreshTokenRepository.save(existing);
            throw new DomainException(HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED", "Refresh token expired");
        }

        AppUser user = existing.getUser();
        if (!user.isActive()) {
            refreshTokenRepository.revokeAllForUser(user.getId(), now);
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Account is deactivated");
        }

        AuthSessionResult rotated = issueSession(user, existing.getFamilyId(), userAgent, ipAddress, now);
        RefreshToken replacement = refreshTokenRepository.findByTokenHash(
                tokenService.hashRefreshToken(rotated.rawRefreshToken())
        ).orElseThrow();
        existing.markRotated(replacement.getId(), now);
        refreshTokenRepository.save(existing);

        return rotated;
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        String tokenHash = tokenService.hashRefreshToken(rawRefreshToken);
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            token.revoke(Instant.now());
            refreshTokenRepository.save(token);
        });
    }

    @Transactional
    public void logoutAllDevices(UUID userId) {
        refreshTokenRepository.revokeAllForUser(userId, Instant.now());
    }

    @Transactional(readOnly = true)
    public AuthResponse.UserProfile getProfile(UUID userId) {
        AppUser user = userRepository.findWithRolesAndPermissionsById(userId)
                .orElseThrow(() -> new DomainException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "User not found"));
        List<UserPermissionOverride> overrides = overrideRepository.findAllByUserId(userId);
        Set<String> permissions = user.resolveEffectivePermissions(overrides);
        return toProfile(user, permissions);
    }

    private AuthSessionResult issueSession(
            AppUser user,
            UUID familyId,
            String userAgent,
            String ipAddress,
            Instant now
    ) {
        List<UserPermissionOverride> overrides = overrideRepository.findAllByUserId(user.getId());
        Set<String> effectivePermissions = user.resolveEffectivePermissions(overrides);

        String accessToken = tokenService.createAccessToken(user, effectivePermissions, now);
        String rawRefreshToken = tokenService.generateOpaqueRefreshToken();
        String refreshHash = tokenService.hashRefreshToken(rawRefreshToken);

        RefreshToken refreshEntity = RefreshToken.issue(
                user,
                familyId,
                refreshHash,
                tokenService.refreshTokenExpiresAt(now),
                now,
                truncate(userAgent, 255),
                truncate(ipAddress, 64)
        );
        refreshTokenRepository.save(refreshEntity);

        AuthResponse response = new AuthResponse(
                accessToken,
                "Bearer",
                tokenService.accessTokenTtlSeconds(),
                toProfile(user, effectivePermissions)
        );
        return new AuthSessionResult(response, rawRefreshToken);
    }

    private AuthResponse.UserProfile toProfile(AppUser user, Set<String> permissions) {
        List<String> roles = user.getRoles().stream()
                .map(Role::getCode)
                .sorted()
                .toList();
        return new AuthResponse.UserProfile(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getPreferredLocale(),
                roles,
                permissions.stream().sorted().toList()
        );
    }

    private static String truncate(String value, int maxLen) {
        if (value == null) return null;
        return value.length() > maxLen ? value.substring(0, maxLen) : value;
    }
}