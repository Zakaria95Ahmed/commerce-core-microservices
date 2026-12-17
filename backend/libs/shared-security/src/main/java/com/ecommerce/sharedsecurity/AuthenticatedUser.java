package com.ecommerce.sharedsecurity;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Immutable representation of the currently authenticated user extracted from JWT claims.
 * Compatible with both internal Spring Security JWT (Phase 1) and Keycloak OIDC (Phase 9).
 */
public record AuthenticatedUser(
        UUID userId,
        String username,
        String preferredLocale,
        Set<String> roles,
        Set<String> permissions
) {

    public boolean hasPermission(String permissionCode) {
        return permissionCode != null && permissions.contains(permissionCode);
    }

    public boolean hasRole(String roleCode) {
        return roleCode != null && roles.contains(roleCode);
    }

    public static Optional<AuthenticatedUser> current() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof Jwt jwt)) {
            return Optional.empty();
        }

        UUID id = UUID.fromString(jwt.getSubject());
        String username = jwt.getClaimAsString("username");
        String locale = Optional.ofNullable(jwt.getClaimAsString("locale")).orElse("ar");

        List<String> rolesClaim = jwt.getClaimAsStringList("roles");
        Set<String> roles = rolesClaim == null ? Set.of() : Set.copyOf(rolesClaim);

        Set<String> permissions = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> !a.startsWith("ROLE_"))
                .collect(Collectors.toUnmodifiableSet());

        return Optional.of(new AuthenticatedUser(id, username, locale, roles, permissions));
    }
}