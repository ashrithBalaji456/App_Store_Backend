package com.ashrithlabs.appstore.application.repository;

import com.ashrithlabs.appstore.application.entity.ApplicationCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApplicationCategoryRepository extends JpaRepository<ApplicationCategory, UUID> {
    Optional<ApplicationCategory> findBySlugIgnoreCase(String slug);
    boolean existsBySlugIgnoreCase(String slug);
    boolean existsByNameIgnoreCase(String name);
    boolean existsBySlugIgnoreCaseAndIdNot(String slug, UUID id);
    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);
    List<ApplicationCategory> findAllByOrderByDisplayOrderAscNameAsc();
}
