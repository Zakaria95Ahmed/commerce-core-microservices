package com.ecommerce.customer.infrastructure.persistence;

import com.ecommerce.customer.domain.entity.CrmContact;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CrmContactRepository extends JpaRepository<CrmContact, UUID> {

    Optional<CrmContact> findByEmailIgnoreCase(String email);

    List<CrmContact> findAllByOrderByUpdatedAtDesc();
}