package com.ecommerce.support.infrastructure.persistence;

import com.ecommerce.support.domain.entity.SupportTicket;
import com.ecommerce.support.domain.model.TicketStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, UUID> {

    @EntityGraph(attributePaths = {"replies"})
    Optional<SupportTicket> findWithRepliesById(UUID id);

    @EntityGraph(attributePaths = {"replies"})
    Optional<SupportTicket> findWithRepliesByTrackingCode(UUID trackingCode);

    @EntityGraph(attributePaths = {"replies"})
    List<SupportTicket> findAllWithRepliesByIdIn(Collection<UUID> ids);

    @Query("""
            SELECT t.id FROM SupportTicket t
            WHERE (:status IS NULL OR t.status = :status)
              AND (:q = ''
                   OR LOWER(t.ticketNumber) LIKE CONCAT('%', :q, '%')
                   OR LOWER(t.customerName) LIKE CONCAT('%', :q, '%')
                   OR LOWER(t.subject) LIKE CONCAT('%', :q, '%'))
            ORDER BY t.updatedAt DESC, t.id DESC
            """)
    Page<UUID> searchTicketIds(@Param("q") String q, @Param("status") TicketStatus status, Pageable pageable);
}