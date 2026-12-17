package com.ecommerce.identity.web;

import com.ecommerce.identity.application.AuthService;
import com.ecommerce.identity.infrastructure.security.TokenService;
import com.ecommerce.identity.web.dto.AuthResponse;
import com.ecommerce.identity.web.dto.LoginRequest;
import com.ecommerce.identity.web.dto.PasswordResetDtos.ForgotPasswordRequest;
import com.ecommerce.identity.web.dto.PasswordResetDtos.PasswordResetMessageResponse;
import com.ecommerce.identity.web.dto.PasswordResetDtos.ResetPasswordRequest;
import com.ecommerce.identity.web.dto.RegisterRequest;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedweb.error.DomainException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    public static final String REFRESH_COOKIE_NAME = "ecom_refresh_token";

    private final AuthService authService;
    private final TokenService tokenService;
    private final boolean cookieSecure;
    private final String cookieSameSite;

    public AuthController(
            AuthService authService,
            TokenService tokenService,
            @Value("${app.security.cookie.secure:false}") boolean cookieSecure,
            @Value("${app.security.cookie.same-site:Lax}") String cookieSameSite
    ) {
        this.authService = authService;
        this.tokenService = tokenService;
        this.cookieSecure = cookieSecure;
        this.cookieSameSite = cookieSameSite;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        AuthService.AuthSessionResult result = authService.register(
                request,
                httpRequest.getHeader("User-Agent"),
                httpRequest.getRemoteAddr()
        );
        setRefreshCookie(httpResponse, result.rawRefreshToken(), tokenService.refreshTokenTtlSeconds());
        return ResponseEntity.status(HttpStatus.CREATED).body(result.response());
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        AuthService.AuthSessionResult result = authService.login(
                request,
                httpRequest.getHeader("User-Agent"),
                httpRequest.getRemoteAddr()
        );
        setRefreshCookie(httpResponse, result.rawRefreshToken(), tokenService.refreshTokenTtlSeconds());
        return ResponseEntity.ok(result.response());
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<PasswordResetMessageResponse> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request,
            HttpServletRequest httpRequest
    ) {
        authService.requestPasswordReset(request, httpRequest.getRemoteAddr());
        return ResponseEntity.ok(new PasswordResetMessageResponse(
                "ACCEPTED",
                "If an active account matches that email, password reset instructions have been dispatched."
        ));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<PasswordResetMessageResponse> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request
    ) {
        authService.resetPassword(request);
        return ResponseEntity.ok(new PasswordResetMessageResponse(
                "RESET_COMPLETED",
                "Password has been updated and all previous sessions have been revoked."
        ));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        requireCsrfHeader(httpRequest);
        String rawRefreshToken = extractRefreshCookie(httpRequest);
        AuthService.AuthSessionResult result = authService.refresh(
                rawRefreshToken,
                httpRequest.getHeader("User-Agent"),
                httpRequest.getRemoteAddr()
        );
        setRefreshCookie(httpResponse, result.rawRefreshToken(), tokenService.refreshTokenTtlSeconds());
        return ResponseEntity.ok(result.response());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        requireCsrfHeader(httpRequest);
        authService.logout(extractRefreshCookie(httpRequest));
        setRefreshCookie(httpResponse, "", 0);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/logout-all")
    public ResponseEntity<Void> logoutAll(HttpServletResponse httpResponse) {
        AuthenticatedUser current = AuthenticatedUser.current()
                .orElseThrow(() -> new DomainException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required"));
        authService.logoutAllDevices(current.userId());
        setRefreshCookie(httpResponse, "", 0);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public ResponseEntity<AuthResponse.UserProfile> me() {
        AuthenticatedUser current = AuthenticatedUser.current()
                .orElseThrow(() -> new DomainException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required"));
        return ResponseEntity.ok(authService.getProfile(current.userId()));
    }

    private void setRefreshCookie(HttpServletResponse response, String value, long maxAgeSeconds) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE_NAME, value)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite(cookieSameSite)
                .path("/api/v1/auth")
                .maxAge(maxAgeSeconds)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String extractRefreshCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (REFRESH_COOKIE_NAME.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private void requireCsrfHeader(HttpServletRequest request) {
        String xrw = request.getHeader("X-Requested-With");
        if (xrw == null || xrw.isBlank()) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Missing CSRF protection header");
        }
    }
}