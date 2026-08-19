package com.ncjis.service;

import com.ncjis.dto.PageResponse;
import com.ncjis.dto.report.ReportDtos.CreateReportRequest;
import com.ncjis.dto.report.ReportDtos.ReportDTO;
import com.ncjis.dto.report.ReportDtos.UpdateReportRequest;
import com.ncjis.dto.report.ReportDtos.UpdateReportStatusRequest;
import com.ncjis.entity.Report;
import com.ncjis.entity.User;
import com.ncjis.entity.enums.NotificationType;
import com.ncjis.entity.enums.ReportCategory;
import com.ncjis.entity.enums.ReportStatus;
import com.ncjis.entity.enums.RoleCode;
import com.ncjis.exception.BusinessRuleException;
import com.ncjis.exception.ForbiddenException;
import com.ncjis.exception.ResourceNotFoundException;
import com.ncjis.i18n.MessageKeys;
import com.ncjis.mapper.ReportMapper;
import com.ncjis.repository.InvestigationRepository;
import com.ncjis.repository.ReportRepository;
import com.ncjis.repository.UserRepository;
import com.ncjis.repository.spec.ReportSpecifications;
import com.ncjis.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Incident reports.
 *
 * <p>The access rule that runs through this whole class: a {@code CITIZEN} sees and
 * edits only what they filed themselves, while law-enforcement and judicial roles
 * see the whole intake queue. Method-level {@code @PreAuthorize} on the controller
 * decides <em>who may call</em>; the checks here decide <em>which rows they get</em>,
 * which is a distinction the annotations alone cannot express.
 */
@Service
@RequiredArgsConstructor
public class ReportService {

    /** Roles allowed to see every report, regardless of who filed it. */
    private static final Set<RoleCode> FULL_READ_ROLES = Set.of(
            RoleCode.SUPER_ADMIN,
            RoleCode.POLICE_OFFICER,
            RoleCode.INVESTIGATOR,
            RoleCode.JUDGE,
            RoleCode.PROSECUTOR);

    /** A report may still be corrected by its author while nobody has acted on it. */
    private static final Set<ReportStatus> CITIZEN_EDITABLE_STATUSES = Set.of(
            ReportStatus.SUBMITTED,
            ReportStatus.UNDER_REVIEW);

    private final ReportRepository reportRepository;
    private final InvestigationRepository investigationRepository;
    private final UserRepository userRepository;
    private final ReportMapper reportMapper;
    private final ReferenceGenerator referenceGenerator;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    @Transactional
    public ReportDTO create(CreateReportRequest request, UserPrincipal caller) {
        User citizen = userRepository.findById(caller.getId())
                .orElseThrow(() -> ResourceNotFoundException.of("User", caller.getId()));

        Report report = reportRepository.save(Report.builder()
                .reference(referenceGenerator.nextReportReference())
                .citizen(citizen)
                .category(request.category())
                .title(request.title().trim())
                .description(request.description())
                .location(request.location().trim())
                .dateIncident(request.dateIncident())
                .status(ReportStatus.SUBMITTED)
                .build());

        auditLogService.record("REPORT_CREATED", "Report", report.getId(),
                "Report " + report.getReference() + " filed by " + citizen.getEmail());

        notifyPoliceOfNewReport(report);
        return toDto(report);
    }

    @Transactional(readOnly = true)
    public PageResponse<ReportDTO> findAll(UserPrincipal caller, Pageable pageable) {
        var page = canReadEverything(caller)
                ? reportRepository.findAll(pageable)
                : reportRepository.findByCitizenId(caller.getId(), pageable);
        return toPageResponse(page);
    }

    @Transactional(readOnly = true)
    public PageResponse<ReportDTO> search(String term,
                                          ReportStatus status,
                                          ReportCategory category,
                                          UserPrincipal caller,
                                          Pageable pageable) {
        // A citizen's search is silently confined to their own submissions.
        UUID citizenFilter = canReadEverything(caller) ? null : caller.getId();
        String normalisedTerm = StringUtils.hasText(term) ? term.trim() : null;

        return toPageResponse(reportRepository.findAll(
                ReportSpecifications.search(citizenFilter, status, category, normalisedTerm), pageable));
    }

    @Transactional(readOnly = true)
    public ReportDTO findById(UUID id, UserPrincipal caller) {
        Report report = requireReport(id);
        requireReadAccess(report, caller);
        return toDto(report);
    }

    @Transactional(readOnly = true)
    public Report requireReport(UUID id) {
        return reportRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Report", id));
    }

    @Transactional
    public ReportDTO update(UUID id, UpdateReportRequest request, UserPrincipal caller) {
        Report report = requireReport(id);
        requireWriteAccess(report, caller);

        report.setCategory(request.category());
        report.setTitle(request.title().trim());
        report.setDescription(request.description());
        report.setLocation(request.location().trim());
        report.setDateIncident(request.dateIncident());

        Report saved = reportRepository.save(report);
        auditLogService.record("REPORT_UPDATED", "Report", saved.getId(),
                "Report " + saved.getReference() + " updated");
        return toDto(saved);
    }

    /**
     * Status transitions belong to the police, never to the citizen who filed the
     * report — otherwise anyone could mark their own case closed.
     */
    @Transactional
    public ReportDTO updateStatus(UUID id, UpdateReportStatusRequest request, UserPrincipal caller) {
        Report report = requireReport(id);
        ReportStatus previous = report.getStatus();

        if (previous == request.status()) {
            throw new BusinessRuleException(MessageKeys.REPORT_ALREADY_IN_STATUS, previous);
        }
        if (previous == ReportStatus.IN_INVESTIGATION && request.status() == ReportStatus.REJECTED) {
            throw new BusinessRuleException(MessageKeys.REPORT_INVESTIGATED_NOT_REJECTABLE);
        }

        User reviewer = userRepository.findById(caller.getId())
                .orElseThrow(() -> ResourceNotFoundException.of("User", caller.getId()));

        report.setStatus(request.status());
        report.setReviewNote(request.reviewNote());
        report.setReviewedBy(reviewer);

        Report saved = reportRepository.save(report);

        auditLogService.record("REPORT_STATUS_CHANGED", "Report", saved.getId(),
                "Report " + saved.getReference() + " moved to " + request.status(),
                previous.name(), request.status().name());

        notificationService.notifyUser(saved.getCitizen().getId(), NotificationType.STATUS_CHANGE,
                "Report", saved.getId(),
                MessageKeys.REPORT_NOTIFY_STATUS_CHANGED, saved.getReference(), request.status());

        return toDto(saved);
    }

    // --- access rules -------------------------------------------------

    private boolean canReadEverything(UserPrincipal caller) {
        return caller.getRoles().stream().anyMatch(FULL_READ_ROLES::contains);
    }

    private void requireReadAccess(Report report, UserPrincipal caller) {
        if (canReadEverything(caller)) {
            return;
        }
        if (!report.getCitizen().getId().equals(caller.getId())) {
            throw new ForbiddenException(MessageKeys.REPORT_BELONGS_TO_ANOTHER);
        }
    }

    private void requireWriteAccess(Report report, UserPrincipal caller) {
        if (caller.isSuperAdmin()) {
            return;
        }
        if (!report.getCitizen().getId().equals(caller.getId())) {
            throw new ForbiddenException(MessageKeys.REPORT_ONLY_AUTHOR_EDITS);
        }
        if (!CITIZEN_EDITABLE_STATUSES.contains(report.getStatus())) {
            throw new BusinessRuleException(MessageKeys.REPORT_NOT_EDITABLE, report.getStatus());
        }
    }

    // --- helpers ------------------------------------------------------

    private ReportDTO toDto(Report report) {
        UUID investigationId = investigationRepository.findByReportId(report.getId())
                .map(investigation -> investigation.getId())
                .orElse(null);
        return reportMapper.toDto(report, investigationId);
    }

    /** Resolves the investigation id of every row in the page with a single query. */
    private PageResponse<ReportDTO> toPageResponse(org.springframework.data.domain.Page<Report> page) {
        if (page.isEmpty()) {
            return PageResponse.of(page, report -> reportMapper.toDto(report, null));
        }

        var reportIds = page.getContent().stream().map(Report::getId).toList();
        Map<UUID, UUID> investigationIdByReportId = investigationRepository
                .findInvestigationIdsByReportIds(reportIds).stream()
                .collect(Collectors.toMap(row -> (UUID) row[0], row -> (UUID) row[1]));

        return PageResponse.of(page,
                report -> reportMapper.toDto(report, investigationIdByReportId.get(report.getId())));
    }

    private void notifyPoliceOfNewReport(Report report) {
        var recipients = userRepository.findAllByRole(RoleCode.POLICE_OFFICER).stream()
                .filter(User::isEnabled)
                .map(User::getId)
                .toList();
        notificationService.notifyUsers(recipients, NotificationType.ALERT, "Report", report.getId(),
                MessageKeys.REPORT_NOTIFY_NEW, report.getReference(), report.getTitle());
    }
}
