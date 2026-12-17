package com.ecommerce.ordering.infrastructure.persistence;

import com.ecommerce.ordering.domain.entity.CustomerOrder;
import com.ecommerce.ordering.domain.model.OrderStatus;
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

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, UUID> {

    @EntityGraph(attributePaths = {"items", "statusHistory"})
    Optional<CustomerOrder> findWithDetailsById(UUID id);

    @EntityGraph(attributePaths = {"items", "statusHistory"})
    Optional<CustomerOrder> findWithDetailsByTrackingCode(UUID trackingCode);

    @EntityGraph(attributePaths = {"items", "statusHistory"})
    Optional<CustomerOrder> findWithDetailsByIdempotencyKey(String idempotencyKey);

    @EntityGraph(attributePaths = {"items", "statusHistory"})
    List<CustomerOrder> findAllWithDetailsByIdIn(Collection<UUID> ids);

    @Query("""
            SELECT o.id FROM CustomerOrder o
            WHERE o.customerUserId = :userId
              AND o.deletedAt IS NULL
            ORDER BY o.createdAt DESC, o.id DESC
            """)
    Page<UUID> findOrderIdsByCustomerUserId(@Param("userId") UUID userId, Pageable pageable);

    @Query("""
            SELECT o.id FROM CustomerOrder o
            WHERE o.deletedAt IS NULL
              AND (:status IS NULL OR o.orderStatus = :status)
              AND (:q = ''
                   OR LOWER(o.orderNumber) LIKE CONCAT('%', :q, '%')
                   OR LOWER(o.customerName) LIKE CONCAT('%', :q, '%')
                   OR LOWER(o.customerPhone) LIKE CONCAT('%', :q, '%'))
            ORDER BY o.createdAt DESC, o.id DESC
            """)
    Page<UUID> searchAdminOrderIds(
            @Param("q") String q,
            @Param("status") OrderStatus status,
            Pageable pageable
    );

    @Query("""
            SELECT o.id FROM CustomerOrder o
            WHERE o.deletedAt IS NOT NULL
              AND (:q = ''
                   OR LOWER(o.orderNumber) LIKE CONCAT('%', :q, '%')
                   OR LOWER(o.customerName) LIKE CONCAT('%', :q, '%')
                   OR LOWER(o.customerPhone) LIKE CONCAT('%', :q, '%'))
            ORDER BY o.deletedAt DESC, o.id DESC
            """)
    Page<UUID> searchTrashedOrderIds(@Param("q") String q, Pageable pageable);
}