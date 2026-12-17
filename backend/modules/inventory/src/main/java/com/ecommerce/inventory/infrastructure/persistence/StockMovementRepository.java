package com.ecommerce.inventory.infrastructure.persistence;

import com.ecommerce.inventory.domain.entity.StockMovement;
import com.ecommerce.inventory.domain.model.StockMovementType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface StockMovementRepository extends JpaRepository<StockMovement, UUID> {

    @Query("""
            SELECT m FROM StockMovement m
            WHERE (:type IS NULL OR m.movementType = :type)
              AND (:q = ''
                   OR LOWER(m.sku) LIKE CONCAT('%', :q, '%')
                   OR LOWER(m.productNameAr) LIKE CONCAT('%', :q, '%')
                   OR LOWER(COALESCE(m.referenceCode, '')) LIKE CONCAT('%', :q, '%'))
            ORDER BY m.createdAt DESC
            """)
    Page<StockMovement> searchMovements(
            @Param("q") String q,
            @Param("type") StockMovementType type,
            Pageable pageable
    );
}