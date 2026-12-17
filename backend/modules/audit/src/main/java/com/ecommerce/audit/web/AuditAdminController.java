package com.ecommerce.audit.web;

import com.ecommerce.audit.application.AuditService;
import com.ecommerce.audit.web.dto.AuditDtos.AuditLogPageResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/audit")
public class AuditAdminController {

    private final AuditService auditService;

    public AuditAdminController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('audit:read')")
    public AuditLogPageResponse listLogs(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "entityType", required = false) String entityType,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "30") int size
    ) {
        return auditService.search(q, entityType, page, size);
    }
}