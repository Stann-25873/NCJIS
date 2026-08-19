package com.ncjis.dto.report;

import com.ncjis.entity.enums.ReportCategory;
import com.ncjis.entity.enums.ReportStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class ReportDtos {

    private ReportDtos() {
    }

    public record ReportDTO(
            UUID id,
            String reference,
            UUID citizenId,
            String citizenName,
            ReportCategory category,
            String title,
            String description,
            String location,
            Instant dateIncident,
            ReportStatus status,
            String reviewNote,
            UUID reviewedById,
            UUID investigationId,
            Instant createdAt,
            Instant updatedAt) {
    }

    /**
     * The filing citizen is taken from the security context, not from the payload:
     * that is what stops one citizen from filing in another's name.
     */
    public record CreateReportRequest(
            @NotNull(message = "{validation.category.required}")
            ReportCategory category,

            @NotBlank(message = "{validation.title.required}")
            @Size(max = 200, message = "{validation.title.tooLong}")
            String title,

            @NotBlank(message = "{validation.description.required}")
            @Size(max = 20_000, message = "{validation.text.tooLong}")
            String description,

            @NotBlank(message = "{validation.location.required}")
            @Size(max = 255, message = "{validation.location.tooLong}")
            String location,

            @NotNull(message = "{validation.dateIncident.required}")
            @PastOrPresent(message = "{validation.date.notInFuture}")
            Instant dateIncident) {
    }

    public record UpdateReportRequest(
            @NotNull(message = "{validation.category.required}")
            ReportCategory category,

            @NotBlank(message = "{validation.title.required}")
            @Size(max = 200, message = "{validation.title.tooLong}")
            String title,

            @NotBlank(message = "{validation.description.required}")
            @Size(max = 20_000, message = "{validation.text.tooLong}")
            String description,

            @NotBlank(message = "{validation.location.required}")
            @Size(max = 255, message = "{validation.location.tooLong}")
            String location,

            @NotNull(message = "{validation.dateIncident.required}")
            @PastOrPresent(message = "{validation.date.notInFuture}")
            Instant dateIncident) {
    }

    public record UpdateReportStatusRequest(
            @NotNull(message = "{validation.status.required}")
            ReportStatus status,

            @Size(max = 20_000, message = "{validation.text.tooLong}")
            String reviewNote) {
    }
}
