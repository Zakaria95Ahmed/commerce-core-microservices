package com.ecommerce.sharedweb.error;

import org.springframework.http.HttpStatus;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * Base application/domain exception carrying a stable machine-readable error code
 * mapped to RFC 9457 Problem Details and translated on the Angular client via I18nService.
 */
public class DomainException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final Map<String, Object> details;

    public DomainException(HttpStatus status, String code, String message) {
        this(status, code, message, Map.of());
    }

    public DomainException(HttpStatus status, String code, String message, Map<String, Object> details) {
        super(message);
        this.status = Objects.requireNonNull(status, "status is required");
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("error code must not be blank");
        }
        this.code = code.trim();
        this.details = details == null ? Map.of() : Collections.unmodifiableMap(details);
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }

    public Map<String, Object> getDetails() {
        return details;
    }
}