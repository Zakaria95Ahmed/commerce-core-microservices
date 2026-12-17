package com.ecommerce.audit.application;

import com.ecommerce.audit.api.AuditRecorder;
import com.ecommerce.audit.domain.entity.AuditLog;
import com.ecommerce.audit.infrastructure.persistence.AuditLogRepository;
import com.ecommerce.audit.web.dto.AuditDtos.AuditLogPageResponse;
import com.ecommerce.audit.web.dto.AuditDtos.AuditLogResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuditService implements AuditRecorder {

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void record(
            UUID actorUserId,
            String actorUsername,
            String action,
            String entityType,
            String entityId,
            String summary,
            String ipAddress
    ) {
        AuditLog entry = AuditLog.create(
                actorUserId,
                actorUsername,
                action,
                entityType,
                entityId,
                summary,
                ipAddress,
                Instant.now()
        );
        repository.save(entry);
    }

    @Transactional(readOnly = true)
    public AuditLogPageResponse search(String q, String entityType, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String cleanQ = (q == null || q.isBlank()) ? "" : q.trim().toLowerCase(Locale.ROOT);
        String cleanEntity = (entityType == null || entityType.isBlank()) ? "" : entityType.trim();

        Page<AuditLog> result = repository.searchLogs(cleanQ, cleanEntity, PageRequest.of(safePage, safeSize));
        var items = result.getContent().stream()
                .map(a -> new AuditLogResponse(
                        a.getId(),
                        a.getActorUserId(),
                        a.getActorUsername(),
                        a.getAction(),
                        a.getEntityType(),
                        a.getEntityId(),
                        a.getSummary(),
                        a.getIpAddress(),
                        a.getOccurredAt()
                ))
                .toList();
        return new AuditLogPageResponse(items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }
}