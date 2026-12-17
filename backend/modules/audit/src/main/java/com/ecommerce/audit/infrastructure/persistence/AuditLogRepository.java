package com.ecommerce.audit.infrastructure.persistence;

import com.ecommerce.audit.domain.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    @Query("""
            SELECT a FROM AuditLog a
            WHERE (:entityType = '' OR LOWER(a.entityType) = LOWER(:entityType))
              AND (:q = ''
                   OR LOWER(a.actorUsername) LIKE CONCAT('%', :q, '%')
                   OR LOWER(a.action) LIKE CONCAT('%', :q, '%')
                   OR LOWER(a.summary) LIKE CONCAT('%', :q, '%'))
            ORDER BY a.occurredAt DESC
            """)
    Page<AuditLog> searchLogs(
            @Param("q") String q,
            @Param("entityType") String entityType,
            Pageable pageable
    );
}