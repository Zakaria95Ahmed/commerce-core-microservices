package com.ecommerce.identity.infrastructure.security;

import com.ecommerce.identity.domain.entity.AppUser;
import com.ecommerce.identity.domain.entity.Role;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

@Service
public class TokenService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final JwtEncoder jwtEncoder;
    private final String issuer;
    private final long accessTokenMinutes;
    private final long refreshTokenDays;

    public TokenService(
            JwtEncoder jwtEncoder,
            @Value("${app.security.jwt.issuer:ecommerce-platform}") String issuer,
            @Value("${app.security.jwt.access-token-minutes:15}") long accessTokenMinutes,
            @Value("${app.security.jwt.refresh-token-days:14}") long refreshTokenDays
    ) {
        this.jwtEncoder = jwtEncoder;
        this.issuer = issuer;
        // Enforce Spec v2.1 maximum Access JWT lifetime of 15 minutes
        this.accessTokenMinutes = Math.min(Math.max(accessTokenMinutes, 1), 15);
        this.refreshTokenDays = Math.max(refreshTokenDays, 1);
    }

    public String createAccessToken(AppUser user, Set<String> effectivePermissions, Instant now) {
        List<String> roleCodes = user.getRoles().stream()
                .map(Role::getCode)
                .sorted()
                .toList();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .expiresAt(now.plus(accessTokenMinutes, ChronoUnit.MINUTES))
                .subject(user.getId().toString())
                .claim("username", user.getUsername())
                .claim("locale", user.getPreferredLocale())
                .claim("roles", roleCodes)
                .claim("permissions", effectivePermissions.stream().sorted().toList())
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public long accessTokenTtlSeconds() {
        return accessTokenMinutes * 60;
    }

    public long refreshTokenTtlSeconds() {
        return refreshTokenDays * 24 * 60 * 60;
    }

    public Instant refreshTokenExpiresAt(Instant now) {
        return now.plus(refreshTokenDays, ChronoUnit.DAYS);
    }

    public String generateOpaqueRefreshToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public String hashRefreshToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }
}