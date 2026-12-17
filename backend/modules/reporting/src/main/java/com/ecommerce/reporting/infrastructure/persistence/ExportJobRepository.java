package com.ecommerce.reporting.infrastructure.persistence;

import com.ecommerce.reporting.domain.entity.ExportJob;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ExportJobRepository extends JpaRepository<ExportJob, UUID> {

    List<ExportJob> findTop30ByOrderByCreatedAtDesc();
}