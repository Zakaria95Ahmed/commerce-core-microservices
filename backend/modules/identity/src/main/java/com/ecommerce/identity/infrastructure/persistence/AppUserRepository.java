package com.ecommerce.identity.infrastructure.persistence;

import com.ecommerce.identity.domain.entity.AppUser;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {

    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    @Query("SELECT u FROM AppUser u WHERE lower(u.username) = lower(:identifier) OR lower(u.email) = lower(:identifier)")
    Optional<AppUser> findWithRolesAndPermissionsByIdentifier(@Param("identifier") String identifier);

    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    Optional<AppUser> findWithRolesAndPermissionsById(UUID id);

    @EntityGraph(attributePaths = {"roles"})
    List<AppUser> findAllByOrderByCreatedAtDesc();

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);
}