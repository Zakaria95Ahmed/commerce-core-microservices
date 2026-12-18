package com.ecommerce.catalog.infrastructure.persistence;

import com.ecommerce.catalog.domain.entity.HeroSlider;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface HeroSliderRepository extends JpaRepository<HeroSlider, UUID> {

    List<HeroSlider> findAllByActiveTrueOrderBySortOrderAscCreatedAtDesc();

    List<HeroSlider> findAllByOrderBySortOrderAscCreatedAtDesc();
}