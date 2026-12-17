package com.ecommerce.audit.api;

import java.util.UUID;

public interface AuditRecorder {

    void record(
            UUID actorUserId,
            String actorUsername,
            String action,
            String entityType,
            String entityId,
            String summary,
            String ipAddress
    );
}