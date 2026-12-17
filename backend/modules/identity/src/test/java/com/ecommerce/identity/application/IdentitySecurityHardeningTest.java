package com.ecommerce.identity.application;

import com.ecommerce.identity.api.IdentityNotificationPort;
import com.ecommerce.identity.domain.entity.AppUser;
import com.ecommerce.identity.domain.entity.PasswordResetToken;
import com.ecommerce.identity.domain.entity.Permission;
import com.ecommerce.identity.domain.entity.Role;
import com.ecommerce.identity.domain.entity.UserPermissionOverride;
import com.ecommerce.identity.infrastructure.persistence.AppUserRepository;
import com.ecommerce.identity.infrastructure.persistence.PasswordResetTokenRepository;
import com.ecommerce.identity.infrastructure.persistence.RefreshTokenRepository;
import com.ecommerce.identity.infrastructure.persistence.RoleRepository;
import com.ecommerce.identity.infrastructure.persistence.UserPermissionOverrideRepository;
import com.ecommerce.identity.infrastructure.security.TokenService;
import com.ecommerce.identity.web.dto.PasswordResetDtos.ResetPasswordRequest;
import com.ecommerce.sharedweb.error.DomainException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IdentitySecurityHardeningTest {

    @Test
    void denyOverrideAlwaysWinsOverRoleAndAllowOverride() {
        Instant now = Instant.now();
        Permission readPerm = Permission.create("order:read", "عرض الطلبات", "View orders");
        Permission hardDeletePerm = Permission.create("order:delete:hard", "حذف نهائي", "Hard delete order");

        Role admin = Role.create("ADMIN", "مدير", "Admin", now);
        admin.grantPermission(readPerm);

        AppUser user = AppUser.create("staff1", "staff1@store.eg", "Staff", "{noop}Pass@1234", "ar", now);
        user.assignRole(admin);

        UserPermissionOverride allowHard = UserPermissionOverride.create(
                user, hardDeletePerm, UserPermissionOverride.Effect.ALLOW, "Temporary grant", now);
        UserPermissionOverride denyRead = UserPermissionOverride.create(
                user, readPerm, UserPermissionOverride.Effect.DENY, "Restricted", now);

        Set<String> effective = user.resolveEffectivePermissions(List.of(allowHard, denyRead));

        assertThat(effective).contains("order:delete:hard");
        assertThat(effective).doesNotContain("order:read");
    }

    @Test
    void resetPasswordConsumesSingleUseTokenAndRevokesAllSessions() {
        AppUserRepository userRepo = mock(AppUserRepository.class);
        RoleRepository roleRepo = mock(RoleRepository.class);
        UserPermissionOverrideRepository overrideRepo = mock(UserPermissionOverrideRepository.class);
        RefreshTokenRepository refreshRepo = mock(RefreshTokenRepository.class);
        PasswordResetTokenRepository resetRepo = mock(PasswordResetTokenRepository.class);
        PasswordEncoder encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
        TokenService tokenService = mock(TokenService.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<IdentityNotificationPort> notifProvider = mock(ObjectProvider.class);

        Instant now = Instant.now();
        AppUser user = AppUser.create("alice", "alice@store.eg", "Alice", encoder.encode("OldPass@123"), "ar", now);
        String rawToken = "1234567890abcdef1234567890abcdef";
        when(tokenService.hashRefreshToken(rawToken)).thenReturn("hashed-token");

        PasswordResetToken token = PasswordResetToken.issue(user, "hashed-token", now.plus(30, ChronoUnit.MINUTES), now, "127.0.0.1");
        when(resetRepo.findByTokenHash("hashed-token")).thenReturn(Optional.of(token));

        AuthService authService = new AuthService(
                userRepo, roleRepo, overrideRepo, refreshRepo, resetRepo, encoder, tokenService, notifProvider);

        authService.resetPassword(new ResetPasswordRequest(rawToken, "NewPass@12345", "NewPass@12345"));

        assertThat(token.isUsed()).isTrue();
        assertThat(encoder.matches("NewPass@12345", user.getPasswordHash())).isTrue();
        verify(refreshRepo).revokeAllForUser(eq(user.getId()), any(Instant.class));

        // Replay of the same token must fail
        assertThatThrownBy(() -> authService.resetPassword(new ResetPasswordRequest(rawToken, "Another@1234", "Another@1234")))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Invalid or expired reset token");
    }
}