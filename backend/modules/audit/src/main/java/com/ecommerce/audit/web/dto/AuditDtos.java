package com.ecommerce.audit.web.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AuditDtos {

    private AuditDtos() {
    }

    public record AuditLogResponse(
            UUID id,
            UUID actorUserId,
            String actorUsername,
            String action,
            String entityType,
            String entityId,
            String summary,
            String ipAddress,
            Instant occurredAt
    ) {
    }

    public record AuditLogPageResponse(
            List<AuditLogResponse> items,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {
    }
}