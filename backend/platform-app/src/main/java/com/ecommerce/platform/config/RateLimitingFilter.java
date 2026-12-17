package com.ecommerce.platform.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory Token Bucket rate limiter protecting sensitive public and admin endpoints
 * (Login, Register, Password Reset, Checkout, Support Tickets, Exports) per Spec v2.1 Section 8.5.
 */
@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    private final boolean enabled;
    private final int authPerMinute;
    private final int checkoutPerMinute;
    private final int generalMutatingPerMinute;
    private final Map<String, TokenBucket> buckets = new ConcurrentHashMap<>();

    public RateLimitingFilter(
            @Value("${app.security.rate-limit.enabled:true}") boolean enabled,
            @Value("${app.security.rate-limit.auth-per-minute:20}") int authPerMinute,
            @Value("${app.security.rate-limit.checkout-per-minute:30}") int checkoutPerMinute,
            @Value("${app.security.rate-limit.general-per-minute:120}") int generalMutatingPerMinute
    ) {
        this.enabled = enabled;
        this.authPerMinute = Math.max(1, authPerMinute);
        this.checkoutPerMinute = Math.max(1, checkoutPerMinute);
        this.generalMutatingPerMinute = Math.max(1, generalMutatingPerMinute);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (!enabled || "OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        Policy policy = resolvePolicy(request.getMethod(), request.getRequestURI());
        if (policy == null) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientKey = policy.scope() + ":" + resolveClientIp(request);
        if (buckets.size() > 20_000) {
            buckets.clear();
        }
        TokenBucket bucket = buckets.computeIfAbsent(clientKey, k -> new TokenBucket(policy.capacity(), policy.refillPerSecond()));
        ConsumptionResult result = bucket.tryConsume(System.nanoTime());

        response.setHeader("X-RateLimit-Limit", String.valueOf(policy.capacity()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(result.remaining()));

        if (!result.allowed()) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", String.valueOf(Math.max(1, result.retryAfterSeconds())));
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            String body = """
                    {"type":"urn:ecommerce:error:rate_limit_exceeded","title":"Too Many Requests","status":429,"detail":"Too many requests. Please slow down and try again shortly.","code":"RATE_LIMIT_EXCEEDED","timestamp":"%s"}
                    """.formatted(Instant.now().toString());
            response.getWriter().write(body);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private Policy resolvePolicy(String method, String uri) {
        if (uri == null) return null;
        if ("POST".equalsIgnoreCase(method)
                && (uri.equals("/api/v1/auth/login")
                || uri.equals("/api/v1/auth/register")
                || uri.equals("/api/v1/auth/forgot-password")
                || uri.equals("/api/v1/auth/reset-password"))) {
            return new Policy("AUTH", authPerMinute, authPerMinute / 60.0);
        }
        if ("POST".equalsIgnoreCase(method)
                && (uri.equals("/api/v1/orders")
                || uri.equals("/api/v1/support/tickets")
                || uri.equals("/api/v1/promotions/validate"))) {
            return new Policy("CHECKOUT", checkoutPerMinute, checkoutPerMinute / 60.0);
        }
        if (uri.contains("/export")) {
            return new Policy("EXPORT", checkoutPerMinute, checkoutPerMinute / 60.0);
        }
        if ("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method)
                || "PATCH".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method)) {
            return new Policy("MUTATE", generalMutatingPerMinute, generalMutatingPerMinute / 60.0);
        }
        return null;
    }

    private static String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
    }

    private record Policy(String scope, int capacity, double refillPerSecond) {}
    private record ConsumptionResult(boolean allowed, int remaining, long retryAfterSeconds) {}

    private static final class TokenBucket {
        private final int capacity;
        private final double refillPerNano;
        private double tokens;
        private long lastRefillNanos;

        TokenBucket(int capacity, double refillPerSecond) {
            this.capacity = capacity;
            this.refillPerNano = refillPerSecond / 1_000_000_000.0;
            this.tokens = capacity;
            this.lastRefillNanos = System.nanoTime();
        }

        synchronized ConsumptionResult tryConsume(long nowNanos) {
            long elapsed = Math.max(0L, nowNanos - lastRefillNanos);
            if (elapsed > 0) {
                tokens = Math.min(capacity, tokens + elapsed * refillPerNano);
                lastRefillNanos = nowNanos;
            }
            if (tokens >= 1.0) {
                tokens -= 1.0;
                return new ConsumptionResult(true, (int) Math.floor(tokens), 0L);
            }
            double needed = 1.0 - tokens;
            long waitSeconds = (long) Math.ceil((needed / refillPerNano) / 1_000_000_000.0);
            return new ConsumptionResult(false, 0, Math.max(1L, waitSeconds));
        }
    }
}