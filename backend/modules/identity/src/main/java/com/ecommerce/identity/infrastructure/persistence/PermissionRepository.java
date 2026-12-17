package com.ecommerce.identity.infrastructure.persistence;

import com.ecommerce.identity.domain.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PermissionRepository extends JpaRepository<Permission, Long> {

    List<Permission> findAllByOrderByCodeAsc();

    Optional<Permission> findByCode(String code);
}