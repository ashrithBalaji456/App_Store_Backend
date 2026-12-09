package com.ashrithlabs.appstore.application.repository;

import com.ashrithlabs.appstore.application.entity.Application;
import com.ashrithlabs.appstore.application.entity.ApplicationStatus;
import com.ashrithlabs.appstore.application.entity.ApplicationType;
import com.ashrithlabs.appstore.common.model.Platform;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class ApplicationSpecifications {

    private ApplicationSpecifications() {}

    public static Specification<Application> filter(
            String query,
            String categorySlug,
            Platform platform,
            ApplicationType type,
            ApplicationStatus status,
            Boolean featured
    ) {
        return (root, criteriaQuery, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("shortDescription")), pattern),
                        cb.like(cb.lower(root.get("slug")), pattern)
                ));
            }

            if (categorySlug != null && !categorySlug.isBlank()) {
                Join<Object, Object> categoryJoin = root.join("category", JoinType.INNER);
                predicates.add(cb.equal(cb.lower(categoryJoin.get("slug")), categorySlug.trim().toLowerCase()));
            }

            if (platform != null) {
                Join<Application, Platform> platformJoin = root.join("supportedPlatforms", JoinType.INNER);
                predicates.add(cb.equal(platformJoin, platform));
                if (criteriaQuery != null) {
                    criteriaQuery.distinct(true);
                }
            }

            if (type != null) {
                predicates.add(cb.equal(root.get("applicationType"), type));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            if (featured != null) {
                predicates.add(cb.equal(root.get("featured"), featured));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
