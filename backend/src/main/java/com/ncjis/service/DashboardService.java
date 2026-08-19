package com.ncjis.service;

import com.ncjis.dto.common.CommonDtos.DashboardDTO;
import com.ncjis.entity.enums.CaseStatus;
import com.ncjis.entity.enums.HearingStatus;
import com.ncjis.entity.enums.InvestigationStatus;
import com.ncjis.entity.enums.PrisonerStatus;
import com.ncjis.entity.enums.ReportStatus;
import com.ncjis.entity.enums.RoleCode;
import com.ncjis.repository.AuditLogRepository;
import com.ncjis.repository.CourtHearingRepository;
import com.ncjis.repository.InvestigationRepository;
import com.ncjis.repository.JudicialCaseRepository;
import com.ncjis.repository.PrisonerRepository;
import com.ncjis.repository.ReportRepository;
import com.ncjis.repository.SuspectRepository;
import com.ncjis.repository.UserRepository;
import com.ncjis.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Read-only statistics for the four role dashboards.
 *
 * <p>Every figure comes from an aggregate query rather than from loading rows and
 * counting them in Java, so a dashboard costs a fixed handful of queries no matter
 * how large the database grows.
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final UserRepository userRepository;
    private final ReportRepository reportRepository;
    private final InvestigationRepository investigationRepository;
    private final SuspectRepository suspectRepository;
    private final JudicialCaseRepository caseRepository;
    private final CourtHearingRepository hearingRepository;
    private final PrisonerRepository prisonerRepository;
    private final AuditLogRepository auditLogRepository;

    @Transactional(readOnly = true)
    public DashboardDTO superAdmin() {
        Instant since = Instant.now().minus(7, ChronoUnit.DAYS);

        Map<String, Long> counters = new LinkedHashMap<>();
        counters.put("users", userRepository.count());
        counters.put("reports", reportRepository.count());
        counters.put("investigations", investigationRepository.count());
        counters.put("cases", caseRepository.count());
        counters.put("prisoners", prisonerRepository.count());
        counters.put("auditEventsLast7Days", auditLogRepository.countByOccurredAtAfter(since));

        Map<String, Map<String, Long>> breakdowns = new LinkedHashMap<>();
        breakdowns.put("reportsByStatus", toBreakdown(reportRepository.countGroupedByStatus()));
        breakdowns.put("reportsByCategory", toBreakdown(reportRepository.countGroupedByCategory()));
        breakdowns.put("investigationsByStatus", toBreakdown(investigationRepository.countGroupedByStatus()));
        breakdowns.put("casesByStatus", toBreakdown(caseRepository.countGroupedByStatus()));
        breakdowns.put("prisonersByStatus", toBreakdown(prisonerRepository.countGroupedByStatus()));
        breakdowns.put("usersByRole", usersByRole());

        return new DashboardDTO("SUPER_ADMIN", Instant.now(), counters, breakdowns);
    }

    @Transactional(readOnly = true)
    public DashboardDTO police(UserPrincipal caller) {
        Map<String, Long> counters = new LinkedHashMap<>();
        counters.put("reportsAwaitingReview", reportRepository.countByStatus(ReportStatus.SUBMITTED));
        counters.put("reportsUnderReview", reportRepository.countByStatus(ReportStatus.UNDER_REVIEW));
        counters.put("openInvestigations", investigationRepository.countByStatus(InvestigationStatus.OPEN));
        counters.put("activeInvestigations", investigationRepository.countByStatus(InvestigationStatus.IN_PROGRESS));
        counters.put("myInvestigations", investigationRepository.countInvolving(caller.getId()));
        counters.put("suspectsInCustody", suspectRepository.countByInCustodyTrue());

        Map<String, Map<String, Long>> breakdowns = new LinkedHashMap<>();
        breakdowns.put("reportsByStatus", toBreakdown(reportRepository.countGroupedByStatus()));
        breakdowns.put("reportsByCategory", toBreakdown(reportRepository.countGroupedByCategory()));
        breakdowns.put("investigationsByStatus", toBreakdown(investigationRepository.countGroupedByStatus()));

        return new DashboardDTO("POLICE", Instant.now(), counters, breakdowns);
    }

    @Transactional(readOnly = true)
    public DashboardDTO judicial(UserPrincipal caller) {
        Map<String, Long> counters = new LinkedHashMap<>();
        counters.put("casesFiled", caseRepository.countByStatus(CaseStatus.FILED));
        counters.put("casesScheduled", caseRepository.countByStatus(CaseStatus.SCHEDULED));
        counters.put("casesInTrial", caseRepository.countByStatus(CaseStatus.IN_TRIAL));
        counters.put("casesDecided", caseRepository.countByStatus(CaseStatus.DECIDED));
        counters.put("myCases", caseRepository.countAssignedTo(caller.getId()));
        counters.put("upcomingHearings",
                hearingRepository.countByStatusAndScheduledAtAfter(HearingStatus.SCHEDULED, Instant.now()));
        counters.put("investigationsAwaitingTransfer",
                investigationRepository.countByStatus(InvestigationStatus.PENDING_REVIEW));

        Map<String, Map<String, Long>> breakdowns = new LinkedHashMap<>();
        breakdowns.put("casesByStatus", toBreakdown(caseRepository.countGroupedByStatus()));

        return new DashboardDTO("JUDICIAL", Instant.now(), counters, breakdowns);
    }

    @Transactional(readOnly = true)
    public DashboardDTO prison() {
        Map<String, Long> counters = new LinkedHashMap<>();
        counters.put("incarcerated", prisonerRepository.countByStatus(PrisonerStatus.INCARCERATED));
        counters.put("onParole", prisonerRepository.countByStatus(PrisonerStatus.ON_PAROLE));
        counters.put("released", prisonerRepository.countByStatus(PrisonerStatus.RELEASED));
        counters.put("totalRecords", prisonerRepository.count());

        Map<String, Map<String, Long>> breakdowns = new LinkedHashMap<>();
        breakdowns.put("prisonersByStatus", toBreakdown(prisonerRepository.countGroupedByStatus()));
        breakdowns.put("occupancyByFacility",
                toBreakdown(prisonerRepository.countByFacilityForStatus(PrisonerStatus.INCARCERATED)));

        return new DashboardDTO("PRISON", Instant.now(), counters, breakdowns);
    }

    private Map<String, Long> usersByRole() {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (RoleCode role : RoleCode.values()) {
            counts.put(role.name(), userRepository.countByRole(role));
        }
        return counts;
    }

    /** Turns a {@code [key, count]} aggregate result into a plain string-keyed map. */
    private Map<String, Long> toBreakdown(List<Object[]> rows) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (Object[] row : rows) {
            String key = row[0] == null ? "UNKNOWN" : row[0].toString();
            counts.put(key, ((Number) row[1]).longValue());
        }
        return counts;
    }
}
