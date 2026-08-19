package com.ncjis.repository.spec;

import com.ncjis.entity.Prisoner;
import com.ncjis.entity.enums.PrisonerStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

/** Optional filters for {@code GET /api/prisoners}. See {@link ReportSpecifications} for why. */
public final class PrisonerSpecifications {

    private PrisonerSpecifications() {
    }

    public static Specification<Prisoner> hasStatus(PrisonerStatus status) {
        if (status == null) {
            return null;
        }
        return (root, query, builder) -> builder.equal(root.get("status"), status);
    }

    public static Specification<Prisoner> inFacility(String facility) {
        if (facility == null || facility.isBlank()) {
            return null;
        }
        String normalised = facility.trim().toLowerCase();
        return (root, query, builder) -> builder.equal(builder.lower(root.get("facility")), normalised);
    }

    public static Specification<Prisoner> matchesText(String term) {
        if (term == null || term.isBlank()) {
            return null;
        }
        String pattern = "%" + term.trim().toLowerCase() + "%";
        return (root, query, builder) -> {
            Predicate firstName = builder.like(builder.lower(root.get("firstName")), pattern);
            Predicate lastName = builder.like(builder.lower(root.get("lastName")), pattern);
            Predicate reference = builder.like(builder.lower(root.get("reference")), pattern);
            return builder.or(firstName, lastName, reference);
        };
    }

    public static Specification<Prisoner> search(PrisonerStatus status, String facility, String term) {
        return Specification.allOf(hasStatus(status), inFacility(facility), matchesText(term));
    }
}
