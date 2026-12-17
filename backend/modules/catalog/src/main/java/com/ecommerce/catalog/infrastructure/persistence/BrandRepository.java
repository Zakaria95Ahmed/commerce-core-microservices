package com.ecommerce.catalog.infrastructure.persistence;

import com.ecommerce.catalog.domain.entity.Brand;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BrandRepository extends JpaRepository<Brand, Long> {

    List<Brand> findAllByDeletedAtIsNullAndActiveTrueOrderBySortOrderAscIdAsc();

    List<Brand> findAllByDeletedAtIsNullOrderBySortOrderAscIdAsc();

    List<Brand> findAllByDeletedAtIsNotNullOrderByDeletedAtDescIdDesc();

    boolean existsBySlugIgnoreCase(String slug);

    boolean existsBySlugIgnoreCaseAndIdNot(String slug, Long id);
}