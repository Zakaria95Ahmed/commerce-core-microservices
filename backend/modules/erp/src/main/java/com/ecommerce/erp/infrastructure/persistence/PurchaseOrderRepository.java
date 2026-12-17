package com.ecommerce.erp.infrastructure.persistence;

import com.ecommerce.erp.domain.entity.PurchaseOrder;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, UUID> {

    @EntityGraph(attributePaths = {"supplier", "items"})
    List<PurchaseOrder> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"supplier", "items"})
    Optional<PurchaseOrder> findWithDetailsById(UUID id);
}