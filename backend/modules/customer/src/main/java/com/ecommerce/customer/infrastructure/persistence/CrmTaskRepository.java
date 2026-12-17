package com.ecommerce.customer.infrastructure.persistence;

import com.ecommerce.customer.domain.entity.CrmTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CrmTaskRepository extends JpaRepository<CrmTask, UUID> {

    List<CrmTask> findAllByCustomerEmailIgnoreCaseOrderByCreatedAtDesc(String customerEmail);

    List<CrmTask> findAllByOrderByDueDateAscCreatedAtDesc();
}