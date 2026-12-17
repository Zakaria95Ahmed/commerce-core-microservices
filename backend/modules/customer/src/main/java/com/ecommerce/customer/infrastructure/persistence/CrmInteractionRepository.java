package com.ecommerce.customer.infrastructure.persistence;

import com.ecommerce.customer.domain.entity.CrmInteraction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CrmInteractionRepository extends JpaRepository<CrmInteraction, UUID> {

    List<CrmInteraction> findAllByCustomerEmailIgnoreCaseOrderByCreatedAtDesc(String customerEmail);

    List<CrmInteraction> findAllByOrderByCreatedAtDesc();
}