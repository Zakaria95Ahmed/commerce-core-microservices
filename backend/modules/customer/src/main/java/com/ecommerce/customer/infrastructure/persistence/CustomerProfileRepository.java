package com.ecommerce.customer.infrastructure.persistence;

import com.ecommerce.customer.domain.entity.CustomerProfile;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerProfileRepository extends JpaRepository<CustomerProfile, UUID> {

    @EntityGraph(attributePaths = {"addresses"})
    Optional<CustomerProfile> findWithAddressesByUserId(UUID userId);

    @EntityGraph(attributePaths = {"addresses"})
    List<CustomerProfile> findAllByOrderByCreatedAtDesc();
}