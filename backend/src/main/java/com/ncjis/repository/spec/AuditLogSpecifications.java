package com.ncjis.repository.spec;

import com.ncjis.entity.AuditLog;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.UUID;

/** Optional filters for {@code GET /api/audit-logs}. See {@link ReportSpecifications} for why. */
public final class AuditLogSpecifications {

    private AuditLogSpecifications() {
    }

    public static Specification<AuditLog> byUser(UUID userId) {
        if (userId == null) {
            return null;
        }
        return (root, query, builder) -> builder.equal(root.get("user").get("id"), userId);
    }

    public static Specification<AuditLog> byAction(String action) {
        if (action == null || action.isBlank()) {
            return null;
        }
        return (root, query, builder) -> builder.equal(root.get("action"), action.trim());
    }

    public static Specification<AuditLog> byEntityType(String entityType) {
        if (entityType == null || entityType.isBlank()) {
            return null;
        }
        return (root, query, builder) -> builder.equal(root.get("entityType"), entityType.trim());
    }

    public static Specification<AuditLog> occurredFrom(Instant from) {
        if (from == null) {
            return null;
        }
        return (root, query, builder) -> builder.greaterThanOrEqualTo(root.get("occurredAt"), from);
    }

    public static Specification<AuditLog> occurredUntil(Instant to) {
        if (to == null) {
            return null;
        }
        return (root, query, builder) -> builder.lessThanOrEqualTo(root.get("occurredAt"), to);
    }

    public static Specification<AuditLog> search(
            UUID userId, String action, String entityType, Instant from, Instant to) {
        return Specification.allOf(
                byUser(userId), byAction(action), byEntityType(entityType),
                occurredFrom(from), occurredUntil(to));
    }
}
