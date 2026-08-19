package com.ncjis.dto.prison;

import com.ncjis.entity.enums.MovementType;
import com.ncjis.entity.enums.PrisonerStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class PrisonDtos {

    private PrisonDtos() {
    }

    public record PrisonerDTO(
            UUID id,
            String reference,
            UUID caseId,
            String caseReference,
            String firstName,
            String lastName,
            LocalDate dateOfBirth,
            LocalDate sentenceStart,
            LocalDate sentenceEnd,
            String facility,
            String cell,
            PrisonerStatus status,
            Instant releasedAt,
            String notes,
            int movementCount,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record CreatePrisonerRequest(
            UUID caseId,

            @NotBlank(message = "{validation.firstName.required}")
            @Size(max = 80, message = "{validation.name.tooLong}")
            String firstName,

            @NotBlank(message = "{validation.lastName.required}")
            @Size(max = 80, message = "{validation.name.tooLong}")
            String lastName,

            @PastOrPresent(message = "{validation.date.notInFuture}")
            LocalDate dateOfBirth,

            @NotNull(message = "{validation.sentenceStart.required}")
            LocalDate sentenceStart,

            LocalDate sentenceEnd,

            @NotBlank(message = "{validation.facility.required}")
            @Size(max = 120, message = "{validation.facility.tooLong}")
            String facility,

            @Size(max = 40, message = "{validation.cell.tooLong}")
            String cell,

            @Size(max = 20_000, message = "{validation.text.tooLong}")
            String notes) {
    }

    public record UpdatePrisonerRequest(
            @NotBlank(message = "{validation.firstName.required}")
            @Size(max = 80, message = "{validation.name.tooLong}")
            String firstName,

            @NotBlank(message = "{validation.lastName.required}")
            @Size(max = 80, message = "{validation.name.tooLong}")
            String lastName,

            LocalDate sentenceEnd,

            @NotBlank(message = "{validation.facility.required}")
            @Size(max = 120, message = "{validation.facility.tooLong}")
            String facility,

            @Size(max = 40, message = "{validation.cell.tooLong}")
            String cell,

            @NotNull(message = "{validation.status.required}")
            PrisonerStatus status,

            @Size(max = 20_000, message = "{validation.text.tooLong}")
            String notes) {
    }

    public record PrisonerMovementDTO(
            UUID id,
            UUID prisonerId,
            UUID recordedById,
            String recordedByName,
            MovementType movementType,
            String fromFacility,
            String toFacility,
            Instant occurredAt,
            String notes) {
    }

    /**
     * A {@code TRANSFER} must name its destination; the service rejects the payload
     * otherwise and updates the prisoner's current facility accordingly.
     */
    public record CreateMovementRequest(
            @NotNull(message = "{validation.movementType.required}")
            MovementType movementType,

            @Size(max = 120, message = "{validation.facility.tooLong}")
            String toFacility,

            @PastOrPresent(message = "{validation.date.notInFuture}")
            Instant occurredAt,

            @Size(max = 20_000, message = "{validation.text.tooLong}")
            String notes) {
    }

    public record ReleasePrisonerRequest(
            @PastOrPresent(message = "{validation.date.notInFuture}")
            Instant releasedAt,

            @Size(max = 20_000, message = "{validation.text.tooLong}")
            String notes) {
    }
}
