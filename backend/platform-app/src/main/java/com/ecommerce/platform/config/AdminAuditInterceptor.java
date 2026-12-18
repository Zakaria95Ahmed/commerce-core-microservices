package com.ecommerce.platform.config;

import com.ecommerce.audit.api.AuditRecorder;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Set;

@Component
public class AdminAuditInterceptor implements HandlerInterceptor, WebMvcConfigurer {

    private static final Logger log = LoggerFactory.getLogger(AdminAuditInterceptor.class);
    private static final Set<String> MUTATING_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

    private final AuditRecorder auditRecorder;

    public AdminAuditInterceptor(AuditRecorder auditRecorder) {
        this.auditRecorder = auditRecorder;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this).addPathPatterns("/api/v1/admin/**");
    }

    @Override
    public void afterCompletion(@NonNull HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        if (ex != null || !MUTATING_METHODS.contains(request.getMethod())) {
            return;
        }
        int status = response.getStatus();
        if (status < 200 || status >= 300) {
            return;
        }
        try {
            var current = AuthenticatedUser.current();
            String uri = request.getRequestURI();
            String entityType = extractEntityType(uri);
            auditRecorder.record(
                    current.map(AuthenticatedUser::userId).orElse(null),
                    current.map(AuthenticatedUser::username).orElse("system"),
                    request.getMethod() + " " + uri,
                    entityType,
                    null,
                    "Admin operation " + request.getMethod() + " " + uri + " completed (" + status + ")",
                    request.getRemoteAddr()
            );
        } catch (Exception auditEx) {
            log.warn("Audit log write skipped: {}", auditEx.getMessage());
        }
    }

    private static String extractEntityType(String uri) {
        String[] parts = uri.split("/");
        // /api/v1/admin/<module>/...
        return parts.length > 4 ? parts[4].toUpperCase() : "ADMIN";
    }
}
