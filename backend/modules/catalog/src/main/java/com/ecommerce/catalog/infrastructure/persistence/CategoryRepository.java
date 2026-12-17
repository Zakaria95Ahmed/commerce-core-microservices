package com.ecommerce.catalog.infrastructure.persistence;

import com.ecommerce.catalog.domain.entity.Category;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    @EntityGraph(attributePaths = {"translations"})
    List<Category> findAllByDeletedAtIsNullAndActiveTrueOrderBySortOrderAscIdAsc();

    @EntityGraph(attributePaths = {"translations"})
    List<Category> findAllByDeletedAtIsNullOrderBySortOrderAscIdAsc();

    @EntityGraph(attributePaths = {"translations"})
    List<Category> findAllByDeletedAtIsNotNullOrderByDeletedAtDescIdDesc();

    @EntityGraph(attributePaths = {"translations"})
    Optional<Category> findWithTranslationsById(Long id);

    @EntityGraph(attributePaths = {"translations"})
    Optional<Category> findBySlugAndDeletedAtIsNull(String slug);

    boolean existsBySlugIgnoreCase(String slug);

    boolean existsBySlugIgnoreCaseAndIdNot(String slug, Long id);
}