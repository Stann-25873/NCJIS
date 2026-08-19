package com.ncjis.dto.investigation;

import com.ncjis.entity.enums.EvidenceType;
import com.ncjis.entity.enums.InvestigationStatus;
import com.ncjis.entity.enums.ParticipantRole;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class InvestigationDtos {

    private InvestigationDtos() {
    }

    public record InvestigationDTO(
            UUID id,
            String reference,
            UUID reportId,
            String reportReference,
            UUID leadInvestigatorId,
            String leadInvestigatorName,
            UUID openedById,
            String title,
            String summary,
            InvestigationStatus status,
            Instant openedAt,
            Instant closedAt,
            UUID caseId,
            int participantCount,
            int suspectCount,
            int evidenceCount,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record CreateInvestigationRequest(
            @NotNull(message = "{validation.report.required}")
            UUID reportId,

            @NotBlank(message = "{validation.title.required}")
            @Size(max = 200, message = "{validation.title.tooLong}")
            String title,

            @Size(max = 20_000, message = "{validation.text.tooLong}")
            String summary,

            UUID leadInvestigatorId) {
    }

    public record UpdateInvestigationRequest(
            @NotBlank(message = "{validation.title.required}")
            @Size(max = 200, message = "{validation.title.tooLong}")
            String title,

            @Size(max = 20_000, message = "{validation.text.tooLong}")
            String summary,

            @NotNull(message = "{validation.status.required}")
            InvestigationStatus status) {
    }

    public record AssignInvestigatorRequest(
            @NotNull(message = "{validation.user.required}")
            UUID leadInvestigatorId) {
    }

    public record ParticipantDTO(
            UUID id,
            UUID investigationId,
            UUID userId,
            String userName,
            String userEmail,
            ParticipantRole role,
            Instant assignedAt) {
    }

    public record AddParticipantRequest(
            @NotNull(message = "{validation.user.required}")
            UUID userId,

            @NotNull(message = "{validation.role.required}")
            ParticipantRole role) {
    }

    /**
     * One read model for suspects, victims and witnesses. Each of the three fills a
     * different subset of the optional fields, which keeps the API surface small
     * without pretending the three are the same record.
     */
    public record PersonDTO(
            UUID id,
            UUID investigationId,
            String firstName,
            String lastName,
            Integer age,
            String contact,
            String nationalId,
            String description,
            String statement,
            String notes,
            Boolean inCustody,
            Instant createdAt) {
    }

    public record CreateSuspectRequest(
            @NotBlank(message = "{validation.firstName.required}")
            @Size(max = 80, message = "{validation.name.tooLong}")
            String firstName,

            @NotBlank(message = "{validation.lastName.required}")
            @Size(max = 80, message = "{validation.name.tooLong}")
            String lastName,

            @Min(value = 0, message = "{validation.age.min}")
            @Max(value = 130, message = "{validation.age.max}")
            Integer age,

            @Size(max = 60, message = "{validation.nationalId.tooLong}")
            String nationalId,

            @Size(max = 20_000, message = "{validation.text.tooLong}")
            String description,

            Boolean inCustody) {
    }

    public record CreateVictimRequest(
            @NotBlank(message = "{validation.firstName.required}")
            @Size(max = 80, message = "{validation.name.tooLong}")
            String firstName,

            @NotBlank(message = "{validation.lastName.required}")
            @Size(max = 80, message = "{validation.name.tooLong}")
            String lastName,

            @Min(value = 0, message = "{validation.age.min}")
            @Max(value = 130, message = "{validation.age.max}")
            Integer age,

            @Size(max = 180, message = "{validation.contact.tooLong}")
            String contact,

            @Size(max = 20_000, message = "{validation.text.tooLong}")
            String notes) {
    }

    public record CreateWitnessRequest(
            @NotBlank(message = "{validation.firstName.required}")
            @Size(max = 80, message = "{validation.name.tooLong}")
            String firstName,

            @NotBlank(message = "{validation.lastName.required}")
            @Size(max = 80, message = "{validation.name.tooLong}")
            String lastName,

            @Min(value = 0, message = "{validation.age.min}")
            @Max(value = 130, message = "{validation.age.max}")
            Integer age,

            @Size(max = 180, message = "{validation.contact.tooLong}")
            String contact,

            @Size(max = 20_000, message = "{validation.text.tooLong}")
            String statement) {
    }

    public record EvidenceDTO(
            UUID id,
            UUID investigationId,
            UUID collectedById,
            String collectedByName,
            String label,
            String description,
            EvidenceType type,
            String filePath,
            Instant collectedAt,
            Instant createdAt) {
    }

    public record CreateEvidenceRequest(
            @NotBlank(message = "{validation.evidence.label.required}")
            @Size(max = 160, message = "{validation.evidence.label.tooLong}")
            String label,

            @Size(max = 20_000, message = "{validation.text.tooLong}")
            String description,

            @NotNull(message = "{validation.evidence.type.required}")
            EvidenceType type,

            @Size(max = 512, message = "{validation.filePath.tooLong}")
            String filePath) {
    }

    public record InterrogationDTO(
            UUID id,
            UUID investigationId,
            UUID suspectId,
            String suspectName,
            UUID interviewerId,
            String interviewerName,
            Instant conductedAt,
            Integer durationMinutes,
            String notes) {
    }

    public record CreateInterrogationRequest(
            @NotNull(message = "{validation.suspect.required}")
            UUID suspectId,

            @PastOrPresent(message = "{validation.date.notInFuture}")
            Instant conductedAt,

            @NotNull(message = "{validation.duration.required}")
            @Min(value = 0, message = "{validation.duration.min}")
            @Max(value = 1440, message = "{validation.duration.max}")
            Integer durationMinutes,

            @Size(max = 20_000, message = "{validation.text.tooLong}")
            String notes) {
    }

    /** Payload of {@code PUT /api/investigations/{id}/transfer}. */
    public record TransferRequest(
            @Size(max = 200, message = "{validation.title.tooLong}")
            String caseTitle,

            @Size(max = 20_000, message = "{validation.text.tooLong}")
            String summary,

            UUID prosecutorId,
            UUID judgeId) {
    }
}
