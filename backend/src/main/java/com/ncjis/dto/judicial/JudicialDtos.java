package com.ncjis.dto.judicial;

import com.ncjis.entity.enums.CaseStatus;
import com.ncjis.entity.enums.HearingStatus;
import com.ncjis.entity.enums.HearingType;
import com.ncjis.entity.enums.SentenceType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class JudicialDtos {

    private JudicialDtos() {
    }

    public record JudicialCaseDTO(
            UUID id,
            String reference,
            UUID investigationId,
            String investigationReference,
            UUID prosecutorId,
            String prosecutorName,
            UUID judgeId,
            String judgeName,
            String title,
            String summary,
            CaseStatus status,
            Instant filedAt,
            Instant closedAt,
            int decisionCount,
            int hearingCount,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record CreateCaseRequest(
            @NotNull(message = "{validation.investigation.required}")
            UUID investigationId,

            @NotBlank(message = "{validation.title.required}")
            @Size(max = 200, message = "{validation.title.tooLong}")
            String title,

            @Size(max = 20_000, message = "{validation.text.tooLong}")
            String summary,

            UUID prosecutorId,
            UUID judgeId) {
    }

    public record UpdateCaseRequest(
            @NotBlank(message = "{validation.title.required}")
            @Size(max = 200, message = "{validation.title.tooLong}")
            String title,

            @Size(max = 20_000, message = "{validation.text.tooLong}")
            String summary,

            @NotNull(message = "{validation.status.required}")
            CaseStatus status,

            UUID prosecutorId,
            UUID judgeId) {
    }

    public record CourtDecisionDTO(
            UUID id,
            UUID caseId,
            UUID judgeId,
            String judgeName,
            Instant decisionDate,
            SentenceType sentenceType,
            Integer sentenceLengthMonths,
            BigDecimal fineAmount,
            String notes,
            Instant createdAt) {
    }

    /**
     * {@code sentenceLengthMonths} is mandatory for a custodial sentence. That rule
     * depends on another field, so it is enforced in the service rather than by an
     * annotation, and mirrored by the {@code ck_decisions_custodial_length}
     * constraint in migration V005.
     */
    public record CreateDecisionRequest(
            @NotNull(message = "{validation.sentenceType.required}")
            SentenceType sentenceType,

            @Min(value = 0, message = "{validation.sentenceLength.min}")
            Integer sentenceLengthMonths,

            @DecimalMin(value = "0.0", message = "{validation.fine.min}")
            BigDecimal fineAmount,

            Instant decisionDate,

            @Size(max = 20_000, message = "{validation.text.tooLong}")
            String notes) {
    }

    public record CourtHearingDTO(
            UUID id,
            UUID caseId,
            UUID judgeId,
            String judgeName,
            HearingType type,
            HearingStatus status,
            Instant scheduledAt,
            String courtroom,
            String minutes,
            Instant createdAt) {
    }

    public record CreateHearingRequest(
            @NotNull(message = "{validation.hearing.type.required}")
            HearingType type,

            @NotNull(message = "{validation.hearing.scheduledAt.required}")
            Instant scheduledAt,

            @Size(max = 80, message = "{validation.courtroom.tooLong}")
            String courtroom,

            HearingStatus status,

            @Size(max = 20_000, message = "{validation.text.tooLong}")
            String minutes) {
    }
}
