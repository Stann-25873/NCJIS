package com.ncjis.repository.spec;

import com.ncjis.entity.Report;
import com.ncjis.entity.enums.ReportCategory;
import com.ncjis.entity.enums.ReportStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.UUID;

/**
 * Optional filters for {@code GET /api/reports/search}.
 *
 * <p>Built as specifications rather than as one JPQL query with
 * {@code (:param IS NULL OR ...)} branches: a bare parameter compared only to
 * {@code NULL} gives PostgreSQL nothing to infer a type from, and it rejects the
 * statement outright. Composing predicates means an absent filter contributes no
 * SQL at all, which is both correct and a better query plan.
 */
public final class ReportSpecifications {

    private ReportSpecifications() {
    }

    /** Confines the result set to one citizen's own submissions. */
    public static Specification<Report> ownedBy(UUID citizenId) {
        if (citizenId == null) {
            return null;
        }
        return (root, query, builder) -> builder.equal(root.get("citizen").get("id"), citizenId);
    }

    public static Specification<Report> hasStatus(ReportStatus status) {
        if (status == null) {
            return null;
        }
        return (root, query, builder) -> builder.equal(root.get("status"), status);
    }

    public static Specification<Report> hasCategory(ReportCategory category) {
        if (category == null) {
            return null;
        }
        return (root, query, builder) -> builder.equal(root.get("category"), category);
    }

    /** Case-insensitive match across the fields a user would search on. */
    public static Specification<Report> matchesText(String term) {
        if (term == null || term.isBlank()) {
            return null;
        }
        String pattern = "%" + term.trim().toLowerCase() + "%";
        return (root, query, builder) -> {
            Predicate title = builder.like(builder.lower(root.get("title")), pattern);
            Predicate description = builder.like(builder.lower(root.get("description")), pattern);
            Predicate location = builder.like(builder.lower(root.get("location")), pattern);
            Predicate reference = builder.like(builder.lower(root.get("reference")), pattern);
            return builder.or(title, description, location, reference);
        };
    }

    public static Specification<Report> search(
            UUID citizenId, ReportStatus status, ReportCategory category, String term) {
        return Specification.allOf(
                ownedBy(citizenId), hasStatus(status), hasCategory(category), matchesText(term));
    }
}
