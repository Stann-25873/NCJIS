package com.ncjis.service;

import com.ncjis.dto.PageResponse;
import com.ncjis.dto.investigation.InvestigationDtos.TransferRequest;
import com.ncjis.dto.judicial.JudicialDtos.CourtDecisionDTO;
import com.ncjis.dto.judicial.JudicialDtos.CourtHearingDTO;
import com.ncjis.dto.judicial.JudicialDtos.CreateCaseRequest;
import com.ncjis.dto.judicial.JudicialDtos.CreateDecisionRequest;
import com.ncjis.dto.judicial.JudicialDtos.CreateHearingRequest;
import com.ncjis.dto.judicial.JudicialDtos.JudicialCaseDTO;
import com.ncjis.dto.judicial.JudicialDtos.UpdateCaseRequest;
import com.ncjis.entity.CourtDecision;
import com.ncjis.entity.CourtHearing;
import com.ncjis.entity.Investigation;
import com.ncjis.entity.JudicialCase;
import com.ncjis.entity.User;
import com.ncjis.entity.enums.CaseStatus;
import com.ncjis.entity.enums.HearingStatus;
import com.ncjis.entity.enums.NotificationType;
import com.ncjis.entity.enums.RoleCode;
import com.ncjis.entity.enums.SentenceType;
import com.ncjis.exception.BusinessRuleException;
import com.ncjis.exception.DuplicateResourceException;
import com.ncjis.exception.ForbiddenException;
import com.ncjis.exception.ResourceNotFoundException;
import com.ncjis.i18n.MessageKeys;
import com.ncjis.mapper.JudicialMapper;
import com.ncjis.repository.CourtDecisionRepository;
import com.ncjis.repository.CourtHearingRepository;
import com.ncjis.repository.InvestigationRepository;
import com.ncjis.repository.JudicialCaseRepository;
import com.ncjis.repository.UserRepository;
import com.ncjis.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The judicial half of the pipeline: cases, hearings and decisions.
 *
 * <p>A magistrate reads only the cases they are attached to. Administrators see the
 * whole docket, which is what makes oversight and the dashboards possible.
 */
@Service
@RequiredArgsConstructor
public class JudicialCaseService {

    private static final Set<CaseStatus> CLOSED_STATUSES = Set.of(
            CaseStatus.DECIDED,
            CaseStatus.DISMISSED,
            CaseStatus.CLOSED);

    private final JudicialCaseRepository caseRepository;
    private final CourtDecisionRepository decisionRepository;
    private final CourtHearingRepository hearingRepository;
    private final InvestigationRepository investigationRepository;
    private final UserRepository userRepository;
    private final JudicialMapper judicialMapper;
    private final ReferenceGenerator referenceGenerator;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    // --- case lifecycle -----------------------------------------------

    /**
     * Opens the case that a transferred investigation becomes. Called by
     * {@code InvestigationService} inside the transfer transaction, so the
     * investigation is already marked {@code TRANSFERRED} by the time we get here.
     */
    @Transactional
    public JudicialCaseDTO openFromInvestigation(Investigation investigation, TransferRequest request) {
        if (caseRepository.existsByInvestigationId(investigation.getId())) {
            throw new DuplicateResourceException(
                    MessageKeys.CASE_ALREADY_EXISTS, investigation.getReference());
        }

        User prosecutor = request.prosecutorId() == null
                ? null
                : requireUserWithRole(request.prosecutorId(), RoleCode.PROSECUTOR);
        User judge = request.judgeId() == null
                ? null
                : requireUserWithRole(request.judgeId(), RoleCode.JUDGE);

        String title = StringUtils.hasText(request.caseTitle())
                ? request.caseTitle().trim()
                : investigation.getTitle();

        JudicialCase judicialCase = caseRepository.save(JudicialCase.builder()
                .reference(referenceGenerator.nextCaseReference())
                .investigation(investigation)
                .title(title)
                .summary(StringUtils.hasText(request.summary()) ? request.summary() : investigation.getSummary())
                .prosecutor(prosecutor)
                .judge(judge)
                .status(CaseStatus.FILED)
                .filedAt(Instant.now())
                .build());

        auditLogService.record("CASE_OPENED", "JudicialCase", judicialCase.getId(),
                "Case " + judicialCase.getReference() + " opened from investigation "
                        + investigation.getReference());
        notifyAssignees(judicialCase, MessageKeys.CASE_NOTIFY_FILED, judicialCase.getReference());

        return judicialMapper.toDto(judicialCase);
    }

    @Transactional
    public JudicialCaseDTO create(CreateCaseRequest request, UserPrincipal caller) {
        Investigation investigation = investigationRepository.findById(request.investigationId())
                .orElseThrow(() -> ResourceNotFoundException.of("Investigation", request.investigationId()));

        TransferRequest transfer = new TransferRequest(
                request.title(), request.summary(), request.prosecutorId(), request.judgeId());
        return openFromInvestigation(investigation, transfer);
    }

    @Transactional(readOnly = true)
    public PageResponse<JudicialCaseDTO> findAll(CaseStatus status, UserPrincipal caller, Pageable pageable) {
        if (caller.isSuperAdmin()) {
            var page = status == null
                    ? caseRepository.findAll(pageable)
                    : caseRepository.findByStatus(status, pageable);
            return PageResponse.of(page, judicialMapper::toDto);
        }
        return PageResponse.of(caseRepository.findAllAssignedTo(caller.getId(), pageable), judicialMapper::toDto);
    }

    @Transactional(readOnly = true)
    public JudicialCaseDTO findById(UUID id, UserPrincipal caller) {
        JudicialCase judicialCase = requireCase(id);
        requireAccess(judicialCase, caller);
        return judicialMapper.toDto(judicialCase);
    }

    @Transactional(readOnly = true)
    public JudicialCase requireCase(UUID id) {
        return caseRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("JudicialCase", id));
    }

    @Transactional
    public JudicialCaseDTO update(UUID id, UpdateCaseRequest request, UserPrincipal caller) {
        JudicialCase judicialCase = requireCase(id);
        requireAccess(judicialCase, caller);

        CaseStatus previous = judicialCase.getStatus();
        if (CLOSED_STATUSES.contains(previous) && !CLOSED_STATUSES.contains(request.status())) {
            throw new BusinessRuleException(MessageKeys.CASE_REOPEN_NEEDS_APPEAL);
        }

        judicialCase.setTitle(request.title().trim());
        judicialCase.setSummary(request.summary());
        judicialCase.setStatus(request.status());
        if (request.prosecutorId() != null) {
            judicialCase.setProsecutor(requireUserWithRole(request.prosecutorId(), RoleCode.PROSECUTOR));
        }
        if (request.judgeId() != null) {
            judicialCase.setJudge(requireUserWithRole(request.judgeId(), RoleCode.JUDGE));
        }
        if (CLOSED_STATUSES.contains(request.status()) && judicialCase.getClosedAt() == null) {
            judicialCase.setClosedAt(Instant.now());
        }

        JudicialCase saved = caseRepository.save(judicialCase);
        auditLogService.record("CASE_UPDATED", "JudicialCase", saved.getId(),
                "Case " + saved.getReference() + " updated", previous.name(), request.status().name());

        return judicialMapper.toDto(saved);
    }

    // --- decisions ----------------------------------------------------

    @Transactional(readOnly = true)
    public List<CourtDecisionDTO> findDecisions(UUID caseId, UserPrincipal caller) {
        requireAccess(requireCase(caseId), caller);
        return decisionRepository.findByJudicialCaseIdOrderByDecisionDateAsc(caseId).stream()
                .map(judicialMapper::toDto)
                .toList();
    }

    /**
     * Records a verdict. Only a judge (or an administrator) may do so, and a
     * custodial sentence must state its length — the same rule the {@code
     * ck_decisions_custodial_length} constraint enforces in the database.
     */
    @Transactional
    public CourtDecisionDTO addDecision(UUID caseId, CreateDecisionRequest request, UserPrincipal caller) {
        JudicialCase judicialCase = requireCase(caseId);
        requireAccess(judicialCase, caller);

        if (!caller.hasAnyRole(RoleCode.JUDGE, RoleCode.SUPER_ADMIN)) {
            throw new ForbiddenException(MessageKeys.CASE_DECISION_JUDGE_ONLY);
        }
        if (request.sentenceType() == SentenceType.IMPRISONMENT && request.sentenceLengthMonths() == null) {
            throw new BusinessRuleException(MessageKeys.CASE_CUSTODIAL_NEEDS_LENGTH);
        }

        CourtDecision decision = decisionRepository.save(CourtDecision.builder()
                .judicialCase(judicialCase)
                .judge(userRepository.findById(caller.getId()).orElse(null))
                .decisionDate(request.decisionDate() == null ? Instant.now() : request.decisionDate())
                .sentenceType(request.sentenceType())
                .sentenceLengthMonths(request.sentenceLengthMonths())
                .fineAmount(request.fineAmount())
                .notes(request.notes())
                .build());

        // A verdict closes the case, one way or the other.
        judicialCase.setStatus(request.sentenceType() == SentenceType.DISMISSAL
                ? CaseStatus.DISMISSED
                : CaseStatus.DECIDED);
        judicialCase.setClosedAt(Instant.now());
        caseRepository.save(judicialCase);

        auditLogService.record("DECISION_ISSUED", "JudicialCase", caseId,
                "Decision " + request.sentenceType() + " issued on case " + judicialCase.getReference());
        notifyAssignees(judicialCase, MessageKeys.CASE_NOTIFY_DECISION, judicialCase.getReference());

        return judicialMapper.toDto(decision);
    }

    // --- hearings -----------------------------------------------------

    @Transactional(readOnly = true)
    public List<CourtHearingDTO> findHearings(UUID caseId, UserPrincipal caller) {
        requireAccess(requireCase(caseId), caller);
        return hearingRepository.findByJudicialCaseIdOrderByScheduledAtAsc(caseId).stream()
                .map(judicialMapper::toDto)
                .toList();
    }

    @Transactional
    public CourtHearingDTO addHearing(UUID caseId, CreateHearingRequest request, UserPrincipal caller) {
        JudicialCase judicialCase = requireCase(caseId);
        requireAccess(judicialCase, caller);

        CourtHearing hearing = hearingRepository.save(CourtHearing.builder()
                .judicialCase(judicialCase)
                .judge(judicialCase.getJudge())
                .type(request.type())
                .status(request.status() == null ? HearingStatus.SCHEDULED : request.status())
                .scheduledAt(request.scheduledAt())
                .courtroom(request.courtroom())
                .minutes(request.minutes())
                .build());

        if (judicialCase.getStatus() == CaseStatus.FILED || judicialCase.getStatus() == CaseStatus.UNDER_REVIEW) {
            judicialCase.setStatus(CaseStatus.SCHEDULED);
            caseRepository.save(judicialCase);
        }

        auditLogService.record("HEARING_SCHEDULED", "JudicialCase", caseId,
                request.type() + " hearing scheduled on case " + judicialCase.getReference());
        notifyAssignees(judicialCase,
                MessageKeys.CASE_NOTIFY_HEARING, request.type(), judicialCase.getReference());

        return judicialMapper.toDto(hearing);
    }

    // --- access rules -------------------------------------------------

    private void requireAccess(JudicialCase judicialCase, UserPrincipal caller) {
        if (caller.isSuperAdmin()) {
            return;
        }
        boolean assigned = isSameUser(judicialCase.getJudge(), caller)
                || isSameUser(judicialCase.getProsecutor(), caller);
        if (!assigned) {
            throw new ForbiddenException(MessageKeys.CASE_NOT_ASSIGNED, judicialCase.getReference());
        }
    }

    private boolean isSameUser(User user, UserPrincipal caller) {
        return user != null && user.getId().equals(caller.getId());
    }

    private User requireUserWithRole(UUID userId, RoleCode required) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", userId));
        boolean matches = user.getRoles().stream().anyMatch(role -> role.getCode() == required);
        if (!matches) {
            throw new BusinessRuleException(MessageKeys.CASE_USER_MISSING_ROLE, user.getEmail(), required);
        }
        return user;
    }

    private void notifyAssignees(JudicialCase judicialCase, String messageKey, Object... args) {
        notificationService.notifyUsers(
                java.util.Arrays.asList(
                        judicialCase.getJudge() == null ? null : judicialCase.getJudge().getId(),
                        judicialCase.getProsecutor() == null ? null : judicialCase.getProsecutor().getId()),
                NotificationType.ASSIGNMENT, "JudicialCase", judicialCase.getId(), messageKey, args);
    }
}
