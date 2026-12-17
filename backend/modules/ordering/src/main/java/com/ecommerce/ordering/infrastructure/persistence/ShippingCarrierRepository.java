package com.ecommerce.ordering.infrastructure.persistence;

import com.ecommerce.ordering.domain.entity.ShippingCarrier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ShippingCarrierRepository extends JpaRepository<ShippingCarrier, UUID> {

    List<ShippingCarrier> findAllByOrderByNameArAsc();

    List<ShippingCarrier> findAllByActiveTrueOrderByNameArAsc();

    Optional<ShippingCarrier> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, UUID id);
}