package com.ecommerce.identity.infrastructure.persistence;

import com.ecommerce.identity.domain.entity.UserPermissionOverride;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserPermissionOverrideRepository extends JpaRepository<UserPermissionOverride, UUID> {

    @EntityGraph(attributePaths = {"permission"})
    List<UserPermissionOverride> findAllByUserId(UUID userId);

    @EntityGraph(attributePaths = {"permission"})
    Optional<UserPermissionOverride> findByUserIdAndPermissionId(UUID userId, Long permissionId);
}