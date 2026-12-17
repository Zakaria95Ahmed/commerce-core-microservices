package com.ecommerce.identity;

import com.ecommerce.identity.domain.entity.AppUser;
import com.ecommerce.identity.domain.entity.Permission;
import com.ecommerce.identity.domain.entity.RefreshToken;
import com.ecommerce.identity.domain.entity.Role;
import com.ecommerce.identity.domain.entity.UserPermissionOverride;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class IdentityDomainTest {

    @Test
    void shouldLockUserAfterMaxFailedLoginAttemptsAndResetOnSuccess() {
        Instant now = Instant.parse("2026-12-13T12:00:00Z");
        AppUser user = AppUser.create("admin", "admin@store.eg", "Admin", "{bcrypt}hash", "ar", now);

        user.recordFailedLogin(now, 3, 15);
        user.recordFailedLogin(now.plusSeconds(10), 3, 15);
        assertThat(user.isLocked(now.plusSeconds(20))).isFalse();

        user.recordFailedLogin(now.plusSeconds(30), 3, 15);
        assertThat(user.isLocked(now.plusSeconds(60))).isTrue();
        assertThat(user.isLocked(now.plusSeconds(16 * 60))).isFalse();

        user.recordSuccessfulLogin(now.plusSeconds(20 * 60));
        assertThat(user.getFailedLoginAttempts()).isZero();
        assertThat(user.getLockedUntil()).isNull();
    }

    @Test
    void shouldResolveEffectivePermissionsWithDenyPrecedenceAndFailClosedWhenInactive() {
        Instant now = Instant.now();
        Permission read = Permission.create("product:read", "عرض", "Read");
        Permission update = Permission.create("product:update", "تعديل", "Update");
        Permission export = Permission.create("product:export", "تصدير", "Export");

        Role productMgr = Role.create("PRODUCT_MGR", "مدير المنتجات", "Product Manager", now);
        productMgr.grantPermission(read);
        productMgr.grantPermission(update);

        AppUser user = AppUser.create("mgr1", "mgr1@store.eg", "Manager", "hash", "ar", now);
        user.assignRole(productMgr);

        List<UserPermissionOverride> overrides = List.of(
                UserPermissionOverride.create(user, export, UserPermissionOverride.Effect.ALLOW, "Temporary export", now),
                UserPermissionOverride.create(user, update, UserPermissionOverride.Effect.DENY, "Restricted", now)
        );

        Set<String> effective = user.resolveEffectivePermissions(overrides);
        assertThat(effective).containsExactlyInAnyOrder("product:read", "product:export");

        user.deactivate(now);
        assertThat(user.resolveEffectivePermissions(overrides)).isEmpty();
    }

    @Test
    void shouldTrackRefreshTokenRotationAndRevocation() {
        Instant now = Instant.parse("2026-12-13T12:00:00Z");
        AppUser user = AppUser.create("cust1", "cust1@store.eg", "Customer", "hash", "ar", now);
        RefreshToken token = RefreshToken.issue(user, null, "sha256-hash-1", now.plusSeconds(3600), now, "Chrome", "127.0.0.1");

        assertThat(token.isActive(now.plusSeconds(60))).isTrue();
        UUID nextId = UUID.randomUUID();
        token.markRotated(nextId, now.plusSeconds(120));

        assertThat(token.isRevoked()).isTrue();
        assertThat(token.isActive(now.plusSeconds(125))).isFalse();
        assertThat(token.getReplacedById()).isEqualTo(nextId);
    }
}