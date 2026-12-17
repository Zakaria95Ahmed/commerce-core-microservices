package com.ecommerce.erp.infrastructure.persistence;

import com.ecommerce.erp.domain.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SupplierRepository extends JpaRepository<Supplier, UUID> {

    boolean existsByCodeIgnoreCase(String code);

    List<Supplier> findAllByOrderByCreatedAtDesc();
}