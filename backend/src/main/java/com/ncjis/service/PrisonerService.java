package com.ncjis.service;

import com.ncjis.dto.PageResponse;
import com.ncjis.dto.prison.PrisonDtos.CreateMovementRequest;
import com.ncjis.dto.prison.PrisonDtos.CreatePrisonerRequest;
import com.ncjis.dto.prison.PrisonDtos.PrisonerDTO;
import com.ncjis.dto.prison.PrisonDtos.PrisonerMovementDTO;
import com.ncjis.dto.prison.PrisonDtos.ReleasePrisonerRequest;
import com.ncjis.dto.prison.PrisonDtos.UpdatePrisonerRequest;
import com.ncjis.entity.JudicialCase;
import com.ncjis.entity.Prisoner;
import com.ncjis.entity.PrisonerMovement;
import com.ncjis.entity.enums.MovementType;
import com.ncjis.entity.enums.PrisonerStatus;
import com.ncjis.exception.BusinessRuleException;
import com.ncjis.exception.DuplicateResourceException;
import com.ncjis.exception.ResourceNotFoundException;
import com.ncjis.i18n.MessageKeys;
import com.ncjis.i18n.Messages;
import com.ncjis.mapper.PrisonMapper;
import com.ncjis.repository.JudicialCaseRepository;
import com.ncjis.repository.PrisonerMovementRepository;
import com.ncjis.repository.PrisonerRepository;
import com.ncjis.repository.UserRepository;
import com.ncjis.repository.spec.PrisonerSpecifications;
import com.ncjis.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Custody records.
 *
 * <p>Every change of facility or status leaves a movement behind, so a prisoner's
 * whereabouts can always be reconstructed from the history rather than inferred
 * from the current row.
 */
@Service
@RequiredArgsConstructor
public class PrisonerService {

    private static final Set<PrisonerStatus> FINAL_STATUSES = Set.of(
            PrisonerStatus.RELEASED,
            PrisonerStatus.DECEASED);

    private final PrisonerRepository prisonerRepository;
    private final PrisonerMovementRepository movementRepository;
    private final JudicialCaseRepository caseRepository;
    private final UserRepository userRepository;
    private final PrisonMapper prisonMapper;
    private final Messages messages;
    private final ReferenceGenerator referenceGenerator;
    private final AuditLogService auditLogService;

    @Transactional
    public PrisonerDTO create(CreatePrisonerRequest request, UserPrincipal caller) {
        JudicialCase judicialCase = null;
        if (request.caseId() != null) {
            judicialCase = caseRepository.findById(request.caseId())
                    .orElseThrow(() -> ResourceNotFoundException.of("JudicialCase", request.caseId()));
            if (prisonerRepository.existsByJudicialCaseId(judicialCase.getId())) {
                throw new DuplicateResourceException(
                        MessageKeys.PRISONER_CASE_HAS_RECORD, judicialCase.getReference());
            }
        }
        if (request.sentenceEnd() != null && request.sentenceEnd().isBefore(request.sentenceStart())) {
            throw new BusinessRuleException(MessageKeys.PRISONER_SENTENCE_WINDOW);
        }

        Prisoner prisoner = prisonerRepository.save(Prisoner.builder()
                .reference(referenceGenerator.nextPrisonerReference())
                .judicialCase(judicialCase)
                .firstName(request.firstName().trim())
                .lastName(request.lastName().trim())
                .dateOfBirth(request.dateOfBirth())
                .sentenceStart(request.sentenceStart())
                .sentenceEnd(request.sentenceEnd())
                .facility(request.facility().trim())
                .cell(request.cell())
                .status(PrisonerStatus.INCARCERATED)
                .notes(request.notes())
                .build());

        // Intake is itself a movement, so the history starts complete.
        movementRepository.save(PrisonerMovement.builder()
                .prisoner(prisoner)
                .recordedBy(userRepository.findById(caller.getId()).orElse(null))
                .movementType(MovementType.ADMISSION)
                .toFacility(prisoner.getFacility())
                .occurredAt(Instant.now())
                .notes(messages.get(MessageKeys.PRISONER_MOVEMENT_INITIAL_ADMISSION))
                .build());

        auditLogService.record("PRISONER_ADMITTED", "Prisoner", prisoner.getId(),
                "Prisoner " + prisoner.getReference() + " admitted to " + prisoner.getFacility());

        return prisonMapper.toDto(prisoner);
    }

    @Transactional(readOnly = true)
    public PageResponse<PrisonerDTO> findAll(PrisonerStatus status, String facility, String term, Pageable pageable) {
        return PageResponse.of(
                prisonerRepository.findAll(
                        PrisonerSpecifications.search(
                                status,
                                StringUtils.hasText(facility) ? facility.trim() : null,
                                StringUtils.hasText(term) ? term.trim() : null),
                        pageable),
                prisonMapper::toDto);
    }

    @Transactional(readOnly = true)
    public PrisonerDTO findById(UUID id) {
        return prisonMapper.toDto(requirePrisoner(id));
    }

    @Transactional(readOnly = true)
    public Prisoner requirePrisoner(UUID id) {
        return prisonerRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Prisoner", id));
    }

    @Transactional
    public PrisonerDTO update(UUID id, UpdatePrisonerRequest request, UserPrincipal caller) {
        Prisoner prisoner = requirePrisoner(id);

        if (FINAL_STATUSES.contains(prisoner.getStatus()) && request.status() == PrisonerStatus.INCARCERATED) {
            throw new BusinessRuleException(MessageKeys.PRISONER_CANNOT_REINCARCERATE, prisoner.getStatus());
        }
        if (request.sentenceEnd() != null && request.sentenceEnd().isBefore(prisoner.getSentenceStart())) {
            throw new BusinessRuleException(MessageKeys.PRISONER_SENTENCE_WINDOW);
        }

        String previousFacility = prisoner.getFacility();
        PrisonerStatus previousStatus = prisoner.getStatus();

        prisoner.setFirstName(request.firstName().trim());
        prisoner.setLastName(request.lastName().trim());
        prisoner.setSentenceEnd(request.sentenceEnd());
        prisoner.setFacility(request.facility().trim());
        prisoner.setCell(request.cell());
        prisoner.setStatus(request.status());
        prisoner.setNotes(request.notes());

        Prisoner saved = prisonerRepository.save(prisoner);

        // Changing the facility through an edit still has to appear in the history.
        if (!previousFacility.equalsIgnoreCase(saved.getFacility())) {
            movementRepository.save(PrisonerMovement.builder()
                    .prisoner(saved)
                    .recordedBy(userRepository.findById(caller.getId()).orElse(null))
                    .movementType(MovementType.TRANSFER)
                    .fromFacility(previousFacility)
                    .toFacility(saved.getFacility())
                    .occurredAt(Instant.now())
                    .notes(messages.get(MessageKeys.PRISONER_MOVEMENT_FACILITY_CHANGED))
                    .build());
        }

        auditLogService.record("PRISONER_UPDATED", "Prisoner", saved.getId(),
                "Custody record " + saved.getReference() + " updated",
                previousStatus.name(), saved.getStatus().name());

        return prisonMapper.toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<PrisonerMovementDTO> findMovements(UUID prisonerId) {
        requirePrisoner(prisonerId);
        return movementRepository.findByPrisonerIdOrderByOccurredAtDesc(prisonerId).stream()
                .map(prisonMapper::toDto)
                .toList();
    }

    @Transactional
    public PrisonerMovementDTO addMovement(UUID prisonerId, CreateMovementRequest request, UserPrincipal caller) {
        Prisoner prisoner = requirePrisoner(prisonerId);

        if (FINAL_STATUSES.contains(prisoner.getStatus())) {
            throw new BusinessRuleException(MessageKeys.PRISONER_NO_MOVEMENT_FINAL, prisoner.getStatus());
        }
        if (request.movementType() == MovementType.TRANSFER && !StringUtils.hasText(request.toFacility())) {
            throw new BusinessRuleException(MessageKeys.PRISONER_TRANSFER_NEEDS_FACILITY);
        }

        String fromFacility = prisoner.getFacility();

        PrisonerMovement movement = movementRepository.save(PrisonerMovement.builder()
                .prisoner(prisoner)
                .recordedBy(userRepository.findById(caller.getId()).orElse(null))
                .movementType(request.movementType())
                .fromFacility(fromFacility)
                .toFacility(request.toFacility())
                .occurredAt(request.occurredAt() == null ? Instant.now() : request.occurredAt())
                .notes(request.notes())
                .build());

        applyMovementToPrisoner(prisoner, request);
        prisonerRepository.save(prisoner);

        auditLogService.record("PRISONER_MOVEMENT", "Prisoner", prisonerId,
                request.movementType() + " recorded for " + prisoner.getReference());

        return prisonMapper.toDto(movement);
    }

    /**
     * Ends a sentence. Kept separate from the generic update so that a release is
     * always accompanied by a movement and an audit entry, and can never be applied
     * twice.
     */
    @Transactional
    public PrisonerDTO release(UUID prisonerId, ReleasePrisonerRequest request, UserPrincipal caller) {
        Prisoner prisoner = requirePrisoner(prisonerId);

        if (prisoner.getStatus() == PrisonerStatus.RELEASED) {
            throw new BusinessRuleException(MessageKeys.PRISONER_ALREADY_RELEASED, prisoner.getReference());
        }
        if (prisoner.getStatus() == PrisonerStatus.DECEASED) {
            throw new BusinessRuleException(MessageKeys.PRISONER_DECEASED_NOT_RELEASABLE);
        }

        Instant releasedAt = request.releasedAt() == null ? Instant.now() : request.releasedAt();

        prisoner.setStatus(PrisonerStatus.RELEASED);
        prisoner.setReleasedAt(releasedAt);
        prisoner.setCell(null);
        if (prisoner.getSentenceEnd() == null) {
            prisoner.setSentenceEnd(LocalDate.ofInstant(releasedAt, ZoneOffset.UTC));
        }

        Prisoner saved = prisonerRepository.save(prisoner);

        movementRepository.save(PrisonerMovement.builder()
                .prisoner(saved)
                .recordedBy(userRepository.findById(caller.getId()).orElse(null))
                .movementType(MovementType.RELEASE)
                .fromFacility(saved.getFacility())
                .occurredAt(releasedAt)
                .notes(request.notes())
                .build());

        auditLogService.record("PRISONER_RELEASED", "Prisoner", saved.getId(),
                "Prisoner " + saved.getReference() + " released from " + saved.getFacility());

        return prisonMapper.toDto(saved);
    }

    private void applyMovementToPrisoner(Prisoner prisoner, CreateMovementRequest request) {
        switch (request.movementType()) {
            case TRANSFER -> {
                prisoner.setFacility(request.toFacility().trim());
                prisoner.setCell(null);
                prisoner.setStatus(PrisonerStatus.INCARCERATED);
            }
            case PAROLE -> prisoner.setStatus(PrisonerStatus.ON_PAROLE);
            case RETURN -> prisoner.setStatus(PrisonerStatus.INCARCERATED);
            case RELEASE -> {
                prisoner.setStatus(PrisonerStatus.RELEASED);
                prisoner.setReleasedAt(Instant.now());
                prisoner.setCell(null);
            }
            // ADMISSION, COURT_APPEARANCE and MEDICAL are recorded in the history but
            // leave the prisoner where they are.
            case ADMISSION, COURT_APPEARANCE, MEDICAL -> {
            }
        }
    }
}
