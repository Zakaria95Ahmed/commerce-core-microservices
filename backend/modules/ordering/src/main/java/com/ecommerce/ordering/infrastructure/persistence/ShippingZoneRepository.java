package com.ecommerce.ordering.infrastructure.persistence;

import com.ecommerce.ordering.domain.entity.ShippingZone;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ShippingZoneRepository extends JpaRepository<ShippingZone, UUID> {

    List<ShippingZone> findAllByOrderBySortOrderAscNameArAsc();

    List<ShippingZone> findAllByActiveTrueOrderBySortOrderAscNameArAsc();

    Optional<ShippingZone> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, UUID id);
}