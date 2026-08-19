package com.ncjis.dto.common;

import com.ncjis.entity.enums.NotificationType;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public final class CommonDtos {

    private CommonDtos() {
    }

    public record NotificationDTO(
            UUID id,
            UUID userId,
            NotificationType type,
            String entityType,
            UUID entityId,
            String message,
            boolean read,
            Instant readAt,
            Instant createdAt) {
    }

    public record AuditLogDTO(
            Long id,
            UUID userId,
            String userEmail,
            String action,
            String entityType,
            UUID entityId,
            String description,
            String oldValue,
            String newValue,
            String ipAddress,
            Instant occurredAt) {
    }

    /**
     * Dashboard payload. The shape is intentionally open: {@code counters} holds the
     * headline numbers and {@code breakdowns} the per-enum distributions, so a new
     * statistic does not require a new endpoint or a DTO change.
     *
     * @param scope which dashboard produced this, e.g. {@code SUPER_ADMIN}
     */
    public record DashboardDTO(
            String scope,
            Instant generatedAt,
            Map<String, Long> counters,
            Map<String, Map<String, Long>> breakdowns) {
    }
}
