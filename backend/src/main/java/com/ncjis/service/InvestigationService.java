package com.ncjis.service;

import com.ncjis.dto.PageResponse;
import com.ncjis.dto.investigation.InvestigationDtos.AddParticipantRequest;
import com.ncjis.dto.investigation.InvestigationDtos.AssignInvestigatorRequest;
import com.ncjis.dto.investigation.InvestigationDtos.CreateEvidenceRequest;
import com.ncjis.dto.investigation.InvestigationDtos.CreateInterrogationRequest;
import com.ncjis.dto.investigation.InvestigationDtos.CreateInvestigationRequest;
import com.ncjis.dto.investigation.InvestigationDtos.CreateSuspectRequest;
import com.ncjis.dto.investigation.InvestigationDtos.CreateVictimRequest;
import com.ncjis.dto.investigation.InvestigationDtos.CreateWitnessRequest;
import com.ncjis.dto.investigation.InvestigationDtos.EvidenceDTO;
import com.ncjis.dto.investigation.InvestigationDtos.InterrogationDTO;
import com.ncjis.dto.investigation.InvestigationDtos.InvestigationDTO;
import com.ncjis.dto.investigation.InvestigationDtos.ParticipantDTO;
import com.ncjis.dto.investigation.InvestigationDtos.PersonDTO;
import com.ncjis.dto.investigation.InvestigationDtos.UpdateInvestigationRequest;
import com.ncjis.dto.judicial.JudicialDtos.JudicialCaseDTO;
import com.ncjis.dto.investigation.InvestigationDtos.TransferRequest;
import com.ncjis.entity.Evidence;
import com.ncjis.entity.Interrogation;
import com.ncjis.entity.Investigation;
import com.ncjis.entity.InvestigationParticipant;
import com.ncjis.entity.Report;
import com.ncjis.entity.Suspect;
import com.ncjis.entity.User;
import com.ncjis.entity.Victim;
import com.ncjis.entity.Witness;
import com.ncjis.entity.enums.InvestigationStatus;
import com.ncjis.entity.enums.NotificationType;
import com.ncjis.entity.enums.ParticipantRole;
import com.ncjis.entity.enums.ReportStatus;
import com.ncjis.entity.enums.RoleCode;
import com.ncjis.exception.BusinessRuleException;
import com.ncjis.exception.DuplicateResourceException;
import com.ncjis.exception.ForbiddenException;
import com.ncjis.exception.ResourceNotFoundException;
import com.ncjis.i18n.MessageKeys;
import com.ncjis.mapper.InvestigationMapper;
import com.ncjis.repository.EvidenceRepository;
import com.ncjis.repository.InterrogationRepository;
import com.ncjis.repository.InvestigationParticipantRepository;
import com.ncjis.repository.InvestigationRepository;
import com.ncjis.repository.JudicialCaseRepository;
import com.ncjis.repository.ReportRepository;
import com.ncjis.repository.SuspectRepository;
import com.ncjis.repository.UserRepository;
import com.ncjis.repository.VictimRepository;
import com.ncjis.repository.WitnessRepository;
import com.ncjis.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Police investigations and everything recorded against them.
 *
 * <p>Two rules shape this class. First, only sworn personnel may be attached to an
 * investigation, so assignment is validated against the role catalogue rather than
 * accepting any user id. Second, an investigator sees the case files they work on,
 * while officers and administrators see the whole caseload.
 */
@Service
@RequiredArgsConstructor
public class InvestigationService {

    /** Roles that may be attached to an investigation team. */
    private static final Set<RoleCode> FIELD_ROLES = Set.of(
            RoleCode.POLICE_OFFICER,
            RoleCode.INVESTIGATOR,
            RoleCode.SUPER_ADMIN);

    /** Roles that may browse every investigation rather than only their own. */
    private static final Set<RoleCode> FULL_READ_ROLES = Set.of(
            RoleCode.SUPER_ADMIN,
            RoleCode.POLICE_OFFICER,
            RoleCode.PROSECUTOR,
            RoleCode.JUDGE);

    private static final Set<InvestigationStatus> TRANSFERABLE_STATUSES = Set.of(
            InvestigationStatus.IN_PROGRESS,
            InvestigationStatus.PENDING_REVIEW);

    private final InvestigationRepository investigationRepository;
    private final InvestigationParticipantRepository participantRepository;
    private final ReportRepository reportRepository;
    private final UserRepository userRepository;
    private final SuspectRepository suspectRepository;
    private final VictimRepository victimRepository;
    private final WitnessRepository witnessRepository;
    private final EvidenceRepository evidenceRepository;
    private final InterrogationRepository interrogationRepository;
    private final JudicialCaseRepository judicialCaseRepository;
    private final InvestigationMapper investigationMapper;
    private final ReferenceGenerator referenceGenerator;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final JudicialCaseService judicialCaseService;

    // --- investigation lifecycle -------------------------------------

    @Transactional
    public InvestigationDTO create(CreateInvestigationRequest request, UserPrincipal caller) {
        Report report = reportRepository.findById(request.reportId())
                .orElseThrow(() -> ResourceNotFoundException.of("Report", request.reportId()));

        if (investigationRepository.existsByReportId(report.getId())) {
            throw new DuplicateResourceException(
                    MessageKeys.INVESTIGATION_ALREADY_OPEN, report.getReference());
        }
        if (report.getStatus() == ReportStatus.REJECTED) {
            throw new BusinessRuleException(MessageKeys.INVESTIGATION_REPORT_REJECTED);
        }

        User opener = requireUser(caller.getId());
        User lead = request.leadInvestigatorId() == null ? null : requireFieldUser(request.leadInvestigatorId());

        Investigation investigation = Investigation.builder()
                .reference(referenceGenerator.nextInvestigationReference())
                .report(report)
                .openedBy(opener)
                .leadInvestigator(lead)
                .title(request.title().trim())
                .summary(request.summary())
                .status(InvestigationStatus.OPEN)
                .openedAt(Instant.now())
                .build();

        Investigation saved = investigationRepository.save(investigation);

        // Opening an investigation is what moves the originating report out of the
        // queue. The citizen who filed it is told, because from their side this is
        // the first sign that anything is happening.
        report.setStatus(ReportStatus.IN_INVESTIGATION);
        reportRepository.save(report);

        notificationService.notifyUser(report.getCitizen().getId(), NotificationType.STATUS_CHANGE,
                "Report", report.getId(),
                MessageKeys.REPORT_NOTIFY_STATUS_CHANGED,
                report.getReference(), ReportStatus.IN_INVESTIGATION);

        if (lead != null) {
            attachParticipant(saved, lead, ParticipantRole.LEAD_INVESTIGATOR);
            notifyAssignment(saved, lead);
        }

        auditLogService.record("INVESTIGATION_CREATED", "Investigation", saved.getId(),
                "Investigation " + saved.getReference() + " opened on report " + report.getReference());

        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<InvestigationDTO> findAll(InvestigationStatus status,
                                                  UserPrincipal caller,
                                                  Pageable pageable) {
        Page<Investigation> page;
        if (canReadEverything(caller)) {
            page = status == null
                    ? investigationRepository.findAll(pageable)
                    : investigationRepository.findByStatus(status, pageable);
        } else {
            // An investigator only ever sees the files they are attached to.
            page = investigationRepository.findAllInvolving(caller.getId(), pageable);
        }
        return toPageResponse(page);
    }

    @Transactional(readOnly = true)
    public InvestigationDTO findById(UUID id, UserPrincipal caller) {
        Investigation investigation = requireInvestigation(id);
        requireReadAccess(investigation, caller);
        return toDto(investigation);
    }

    @Transactional(readOnly = true)
    public Investigation requireInvestigation(UUID id) {
        return investigationRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Investigation", id));
    }

    @Transactional
    public InvestigationDTO update(UUID id, UpdateInvestigationRequest request, UserPrincipal caller) {
        Investigation investigation = requireInvestigation(id);
        requireWriteAccess(investigation, caller);

        InvestigationStatus previous = investigation.getStatus();
        if (previous == InvestigationStatus.TRANSFERRED && request.status() != InvestigationStatus.TRANSFERRED) {
            throw new BusinessRuleException(MessageKeys.INVESTIGATION_NO_REOPEN_AFTER_TRANSFER);
        }

        investigation.setTitle(request.title().trim());
        investigation.setSummary(request.summary());
        investigation.setStatus(request.status());
        if (request.status() == InvestigationStatus.CLOSED && investigation.getClosedAt() == null) {
            investigation.setClosedAt(Instant.now());
        }

        Investigation saved = investigationRepository.save(investigation);

        if (previous != request.status()) {
            auditLogService.record("INVESTIGATION_STATUS_CHANGED", "Investigation", saved.getId(),
                    "Investigation " + saved.getReference() + " moved to " + request.status(),
                    previous.name(), request.status().name());
        } else {
            auditLogService.record("INVESTIGATION_UPDATED", "Investigation", saved.getId(),
                    "Investigation " + saved.getReference() + " updated");
        }

        return toDto(saved);
    }

    /**
     * Names the lead investigator. Only police and investigators are eligible: a
     * citizen or a prison officer has no business running a criminal enquiry, and
     * that is enforced here rather than left to the caller.
     */
    @Transactional
    public InvestigationDTO assignLead(UUID id, AssignInvestigatorRequest request, UserPrincipal caller) {
        Investigation investigation = requireInvestigation(id);
        User lead = requireFieldUser(request.leadInvestigatorId());

        String previous = investigation.getLeadInvestigator() == null
                ? null
                : investigation.getLeadInvestigator().getEmail();

        investigation.setLeadInvestigator(lead);
        if (investigation.getStatus() == InvestigationStatus.OPEN) {
            investigation.setStatus(InvestigationStatus.IN_PROGRESS);
        }
        Investigation saved = investigationRepository.save(investigation);

        attachParticipant(saved, lead, ParticipantRole.LEAD_INVESTIGATOR);

        auditLogService.record("INVESTIGATION_ASSIGNED", "Investigation", saved.getId(),
                "Investigation " + saved.getReference() + " assigned to " + lead.getEmail(),
                previous, lead.getEmail());
        notifyAssignment(saved, lead);

        return toDto(saved);
    }

    /**
     * Hands the file to the judiciary and creates the corresponding case. This is
     * the one-way door between the police and judicial halves of the system.
     */
    @Transactional
    public JudicialCaseDTO transferToJudiciary(UUID id, TransferRequest request, UserPrincipal caller) {
        Investigation investigation = requireInvestigation(id);
        requireWriteAccess(investigation, caller);

        if (investigation.getStatus() == InvestigationStatus.TRANSFERRED) {
            throw new BusinessRuleException(
                    MessageKeys.INVESTIGATION_ALREADY_TRANSFERRED, investigation.getReference());
        }
        if (!TRANSFERABLE_STATUSES.contains(investigation.getStatus())) {
            throw new BusinessRuleException(
                    MessageKeys.INVESTIGATION_NOT_TRANSFERABLE, investigation.getStatus());
        }
        if (evidenceRepository.countByInvestigationId(investigation.getId()) == 0) {
            throw new BusinessRuleException(MessageKeys.INVESTIGATION_NO_EVIDENCE);
        }

        investigation.setStatus(InvestigationStatus.TRANSFERRED);
        investigation.setClosedAt(Instant.now());
        investigationRepository.save(investigation);

        JudicialCaseDTO judicialCase = judicialCaseService.openFromInvestigation(investigation, request);

        auditLogService.record("INVESTIGATION_TRANSFERRED", "Investigation", investigation.getId(),
                "Investigation " + investigation.getReference() + " transferred as case " + judicialCase.reference());

        return judicialCase;
    }

    // --- team ---------------------------------------------------------

    @Transactional(readOnly = true)
    public List<ParticipantDTO> findParticipants(UUID investigationId, UserPrincipal caller) {
        requireReadAccess(requireInvestigation(investigationId), caller);
        return participantRepository.findByInvestigationIdOrderByAssignedAtAsc(investigationId).stream()
                .map(investigationMapper::toDto)
                .toList();
    }

    @Transactional
    public ParticipantDTO addParticipant(UUID investigationId, AddParticipantRequest request, UserPrincipal caller) {
        Investigation investigation = requireInvestigation(investigationId);
        requireWriteAccess(investigation, caller);

        User user = requireFieldUser(request.userId());
        if (participantRepository.existsByInvestigationIdAndUserId(investigationId, user.getId())) {
            throw new DuplicateResourceException(
                    MessageKeys.INVESTIGATION_PARTICIPANT_DUPLICATE, user.getEmail(), investigation.getReference());
        }

        InvestigationParticipant participant = participantRepository.save(InvestigationParticipant.builder()
                .investigation(investigation)
                .user(user)
                .role(request.role())
                .assignedAt(Instant.now())
                .build());

        auditLogService.record("PARTICIPANT_ADDED", "Investigation", investigationId,
                user.getEmail() + " added to " + investigation.getReference() + " as " + request.role());
        notifyAssignment(investigation, user);

        return investigationMapper.toDto(participant);
    }

    // --- people -------------------------------------------------------

    @Transactional(readOnly = true)
    public List<PersonDTO> findSuspects(UUID investigationId, UserPrincipal caller) {
        requireReadAccess(requireInvestigation(investigationId), caller);
        return suspectRepository.findByInvestigationIdOrderByCreatedAtAsc(investigationId).stream()
                .map(investigationMapper::toDto)
                .toList();
    }

    @Transactional
    public PersonDTO addSuspect(UUID investigationId, CreateSuspectRequest request, UserPrincipal caller) {
        Investigation investigation = requireInvestigation(investigationId);
        requireWriteAccess(investigation, caller);

        Suspect suspect = suspectRepository.save(Suspect.builder()
                .investigation(investigation)
                .firstName(request.firstName().trim())
                .lastName(request.lastName().trim())
                .age(request.age())
                .nationalId(request.nationalId())
                .description(request.description())
                .inCustody(Boolean.TRUE.equals(request.inCustody()))
                .build());

        auditLogService.record("SUSPECT_ADDED", "Investigation", investigationId,
                "Suspect " + suspect.getFirstName() + " " + suspect.getLastName()
                        + " recorded on " + investigation.getReference());
        return investigationMapper.toDto(suspect);
    }

    @Transactional(readOnly = true)
    public List<PersonDTO> findVictims(UUID investigationId, UserPrincipal caller) {
        requireReadAccess(requireInvestigation(investigationId), caller);
        return victimRepository.findByInvestigationIdOrderByCreatedAtAsc(investigationId).stream()
                .map(investigationMapper::toDto)
                .toList();
    }

    @Transactional
    public PersonDTO addVictim(UUID investigationId, CreateVictimRequest request, UserPrincipal caller) {
        Investigation investigation = requireInvestigation(investigationId);
        requireWriteAccess(investigation, caller);

        Victim victim = victimRepository.save(Victim.builder()
                .investigation(investigation)
                .firstName(request.firstName().trim())
                .lastName(request.lastName().trim())
                .age(request.age())
                .contact(request.contact())
                .notes(request.notes())
                .build());

        auditLogService.record("VICTIM_ADDED", "Investigation", investigationId,
                "Victim recorded on " + investigation.getReference());
        return investigationMapper.toDto(victim);
    }

    @Transactional(readOnly = true)
    public List<PersonDTO> findWitnesses(UUID investigationId, UserPrincipal caller) {
        requireReadAccess(requireInvestigation(investigationId), caller);
        return witnessRepository.findByInvestigationIdOrderByCreatedAtAsc(investigationId).stream()
                .map(investigationMapper::toDto)
                .toList();
    }

    @Transactional
    public PersonDTO addWitness(UUID investigationId, CreateWitnessRequest request, UserPrincipal caller) {
        Investigation investigation = requireInvestigation(investigationId);
        requireWriteAccess(investigation, caller);

        Witness witness = witnessRepository.save(Witness.builder()
                .investigation(investigation)
                .firstName(request.firstName().trim())
                .lastName(request.lastName().trim())
                .age(request.age())
                .contact(request.contact())
                .statement(request.statement())
                .build());

        auditLogService.record("WITNESS_ADDED", "Investigation", investigationId,
                "Witness recorded on " + investigation.getReference());
        return investigationMapper.toDto(witness);
    }

    // --- evidence and interrogations ----------------------------------

    @Transactional(readOnly = true)
    public List<EvidenceDTO> findEvidence(UUID investigationId, UserPrincipal caller) {
        requireReadAccess(requireInvestigation(investigationId), caller);
        return evidenceRepository.findByInvestigationIdOrderByCollectedAtAsc(investigationId).stream()
                .map(investigationMapper::toDto)
                .toList();
    }

    @Transactional
    public EvidenceDTO addEvidence(UUID investigationId, CreateEvidenceRequest request, UserPrincipal caller) {
        Investigation investigation = requireInvestigation(investigationId);
        requireWriteAccess(investigation, caller);

        Evidence evidence = evidenceRepository.save(Evidence.builder()
                .investigation(investigation)
                .collectedBy(requireUser(caller.getId()))
                .label(request.label().trim())
                .description(request.description())
                .type(request.type())
                .filePath(StringUtils.hasText(request.filePath()) ? request.filePath().trim() : null)
                .collectedAt(Instant.now())
                .build());

        auditLogService.record("EVIDENCE_ADDED", "Investigation", investigationId,
                "Evidence '" + evidence.getLabel() + "' recorded on " + investigation.getReference());
        return investigationMapper.toDto(evidence);
    }

    @Transactional(readOnly = true)
    public List<InterrogationDTO> findInterrogations(UUID investigationId, UserPrincipal caller) {
        requireReadAccess(requireInvestigation(investigationId), caller);
        return interrogationRepository.findByInvestigationIdOrderByConductedAtAsc(investigationId).stream()
                .map(investigationMapper::toDto)
                .toList();
    }

    @Transactional
    public InterrogationDTO addInterrogation(UUID investigationId,
                                             CreateInterrogationRequest request,
                                             UserPrincipal caller) {
        Investigation investigation = requireInvestigation(investigationId);
        requireWriteAccess(investigation, caller);

        Suspect suspect = suspectRepository.findById(request.suspectId())
                .orElseThrow(() -> ResourceNotFoundException.of("Suspect", request.suspectId()));
        if (!suspect.getInvestigation().getId().equals(investigationId)) {
            throw new BusinessRuleException(MessageKeys.INVESTIGATION_SUSPECT_MISMATCH);
        }

        Interrogation interrogation = interrogationRepository.save(Interrogation.builder()
                .investigation(investigation)
                .suspect(suspect)
                .interviewer(requireUser(caller.getId()))
                .conductedAt(request.conductedAt() == null ? Instant.now() : request.conductedAt())
                .durationMinutes(request.durationMinutes())
                .notes(request.notes())
                .build());

        auditLogService.record("INTERROGATION_RECORDED", "Investigation", investigationId,
                "Interrogation of " + suspect.getLastName() + " recorded on " + investigation.getReference());
        return investigationMapper.toDto(interrogation);
    }

    // --- access rules -------------------------------------------------

    private boolean canReadEverything(UserPrincipal caller) {
        return caller.getRoles().stream().anyMatch(FULL_READ_ROLES::contains);
    }

    private void requireReadAccess(Investigation investigation, UserPrincipal caller) {
        if (canReadEverything(caller) || isOnTeam(investigation, caller)) {
            return;
        }
        throw new ForbiddenException(MessageKeys.INVESTIGATION_NOT_ON_TEAM, investigation.getReference());
    }

    /**
     * Writing is stricter than reading: a prosecutor or judge may consult a file but
     * must not alter the police record, so only the team and administrators pass.
     */
    private void requireWriteAccess(Investigation investigation, UserPrincipal caller) {
        if (caller.hasAnyRole(RoleCode.SUPER_ADMIN, RoleCode.POLICE_OFFICER) || isOnTeam(investigation, caller)) {
            return;
        }
        throw new ForbiddenException(MessageKeys.INVESTIGATION_NOT_ON_TEAM, investigation.getReference());
    }

    private boolean isOnTeam(Investigation investigation, UserPrincipal caller) {
        boolean isLead = investigation.getLeadInvestigator() != null
                && investigation.getLeadInvestigator().getId().equals(caller.getId());
        return isLead || participantRepository.existsByInvestigationIdAndUserId(
                investigation.getId(), caller.getId());
    }

    // --- helpers ------------------------------------------------------

    private User requireUser(UUID id) {
        return userRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("User", id));
    }

    private User requireFieldUser(UUID id) {
        User user = requireUser(id);
        boolean eligible = user.getRoles().stream()
                .map(role -> role.getCode())
                .anyMatch(FIELD_ROLES::contains);
        if (!eligible) {
            throw new BusinessRuleException(MessageKeys.INVESTIGATION_NOT_ELIGIBLE, user.getEmail());
        }
        if (!user.isEnabled()) {
            throw new BusinessRuleException(MessageKeys.INVESTIGATION_ASSIGNEE_DISABLED, user.getEmail());
        }
        return user;
    }

    private void attachParticipant(Investigation investigation, User user, ParticipantRole role) {
        participantRepository.findByInvestigationIdAndUserId(investigation.getId(), user.getId())
                .ifPresentOrElse(
                        existing -> {
                            existing.setRole(role);
                            participantRepository.save(existing);
                        },
                        () -> participantRepository.save(InvestigationParticipant.builder()
                                .investigation(investigation)
                                .user(user)
                                .role(role)
                                .assignedAt(Instant.now())
                                .build()));
    }

    private void notifyAssignment(Investigation investigation, User user) {
        notificationService.notifyUser(user.getId(), NotificationType.ASSIGNMENT,
                "Investigation", investigation.getId(),
                MessageKeys.INVESTIGATION_NOTIFY_ASSIGNED, investigation.getReference());
    }

    private InvestigationDTO toDto(Investigation investigation) {
        UUID caseId = judicialCaseRepository.findByInvestigationId(investigation.getId())
                .map(judicialCase -> judicialCase.getId())
                .orElse(null);
        return investigationMapper.toDto(investigation, caseId);
    }

    /** Resolves the judicial case id of every row in the page with a single query. */
    private PageResponse<InvestigationDTO> toPageResponse(Page<Investigation> page) {
        if (page.isEmpty()) {
            return PageResponse.of(page, investigation -> investigationMapper.toDto(investigation, null));
        }

        var investigationIds = page.getContent().stream().map(Investigation::getId).toList();
        Map<UUID, UUID> caseIdByInvestigationId = judicialCaseRepository
                .findCaseIdsByInvestigationIds(investigationIds).stream()
                .collect(Collectors.toMap(row -> (UUID) row[0], row -> (UUID) row[1]));

        return PageResponse.of(page,
                investigation -> investigationMapper.toDto(
                        investigation, caseIdByInvestigationId.get(investigation.getId())));
    }
}
