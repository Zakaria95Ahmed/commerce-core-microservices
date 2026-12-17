package com.ecommerce.catalog.infrastructure.persistence;

import com.ecommerce.catalog.domain.entity.ProductMedia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ProductMediaRepository extends JpaRepository<ProductMedia, UUID> {

    List<ProductMedia> findAllByProductIdOrderBySortOrderAscCreatedAtAsc(UUID productId);

    List<ProductMedia> findAllByProductIdInOrderBySortOrderAscCreatedAtAsc(Collection<UUID> productIds);

    void deleteAllByProductId(UUID productId);
}