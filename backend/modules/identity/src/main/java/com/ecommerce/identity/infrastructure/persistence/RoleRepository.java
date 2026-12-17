package com.ecommerce.identity.infrastructure.persistence;

import com.ecommerce.identity.domain.entity.Role;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    @EntityGraph(attributePaths = {"permissions"})
    Optional<Role> findByCode(String code);

    @EntityGraph(attributePaths = {"permissions"})
    List<Role> findAllByCodeIn(Collection<String> codes);

    @EntityGraph(attributePaths = {"permissions"})
    List<Role> findAllByOrderByIdAsc();
}