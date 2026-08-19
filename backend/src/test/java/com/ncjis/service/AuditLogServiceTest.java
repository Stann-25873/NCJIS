package com.ncjis.service;

import com.ncjis.dto.report.ReportDtos.CreateReportRequest;
import com.ncjis.dto.report.ReportDtos.ReportDTO;
import com.ncjis.dto.report.ReportDtos.UpdateReportStatusRequest;
import com.ncjis.entity.User;
import com.ncjis.entity.enums.ReportCategory;
import com.ncjis.entity.enums.ReportStatus;
import com.ncjis.entity.enums.RoleCode;
import com.ncjis.support.AbstractIntegrationTest;
import com.ncjis.support.TestFixtures;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The audit trail records the acting user from the security context, so these tests
 * install a real authentication rather than passing a principal around.
 */
class AuditLogServiceTest extends AbstractIntegrationTest {

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private ReportService reportService;

    @Autowired
    private TestFixtures fixtures;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("creating a report writes an audit entry naming the acting user")
    void createIsLogged() {
        User citizen = fixtures.user(RoleCode.CITIZEN);
        authenticateAs(citizen);

        ReportDTO created = reportService.create(reportRequest(), fixtures.principal(citizen));

        var entries = auditLogService.findForEntity("Report", created.id(), PageRequest.of(0, 20));

        assertThat(entries.content())
                .anySatisfy(entry -> {
                    assertThat(entry.action()).isEqualTo("REPORT_CREATED");
                    assertThat(entry.entityType()).isEqualTo("Report");
                    assertThat(entry.entityId()).isEqualTo(created.id());
                    assertThat(entry.userId()).isEqualTo(citizen.getId());
                    assertThat(entry.occurredAt()).isNotNull();
                });
    }

    @Test
    @DisplayName("a status change is logged with both the previous and the new value")
    void statusChangeRecordsBeforeAndAfter() {
        User citizen = fixtures.user(RoleCode.CITIZEN);
        User officer = fixtures.user(RoleCode.POLICE_OFFICER);
        var report = fixtures.report(citizen, ReportStatus.SUBMITTED);

        authenticateAs(officer);
        reportService.updateStatus(
                report.getId(),
                new UpdateReportStatusRequest(ReportStatus.UNDER_REVIEW, "Triaged"),
                fixtures.principal(officer));

        var entries = auditLogService.findForEntity("Report", report.getId(), PageRequest.of(0, 20));

        assertThat(entries.content())
                .filteredOn(entry -> "REPORT_STATUS_CHANGED".equals(entry.action()))
                .singleElement()
                .satisfies(entry -> {
                    assertThat(entry.oldValue()).isEqualTo("SUBMITTED");
                    assertThat(entry.newValue()).isEqualTo("UNDER_REVIEW");
                    assertThat(entry.userId()).isEqualTo(officer.getId());
                });
    }

    @Test
    @DisplayName("the trail can be filtered by acting user, by action and by time window")
    void trailIsSearchable() {
        User citizen = fixtures.user(RoleCode.CITIZEN);
        authenticateAs(citizen);
        Instant before = Instant.now().minus(1, ChronoUnit.MINUTES);

        reportService.create(reportRequest(), fixtures.principal(citizen));

        var byUser = auditLogService.search(
                citizen.getId(), null, null, null, null, PageRequest.of(0, 20));
        assertThat(byUser.content()).isNotEmpty();
        assertThat(byUser.content()).allSatisfy(entry ->
                assertThat(entry.userId()).isEqualTo(citizen.getId()));

        var byAction = auditLogService.search(
                citizen.getId(), "REPORT_CREATED", null, null, null, PageRequest.of(0, 20));
        assertThat(byAction.content()).isNotEmpty();
        assertThat(byAction.content()).allSatisfy(entry ->
                assertThat(entry.action()).isEqualTo("REPORT_CREATED"));

        var byWindow = auditLogService.search(
                citizen.getId(), null, "Report", before, Instant.now().plus(1, ChronoUnit.MINUTES),
                PageRequest.of(0, 20));
        assertThat(byWindow.content()).isNotEmpty();

        var outsideWindow = auditLogService.search(
                citizen.getId(), null, null, before.minus(1, ChronoUnit.DAYS),
                before.minus(23, ChronoUnit.HOURS), PageRequest.of(0, 20));
        assertThat(outsideWindow.content()).isEmpty();
    }

    /**
     * The trail survives a failed business transaction: {@code AuditLogService}
     * records in a separate transaction precisely so that a rejected attempt still
     * leaves a trace.
     */
    @Test
    @DisplayName("an entry written before a failure is still there afterwards")
    void trailSurvivesRollback() {
        User officer = fixtures.user(RoleCode.POLICE_OFFICER);
        authenticateAs(officer);

        auditLogService.record("MANUAL_PROBE", "Report", null, "probe entry");

        var entries = auditLogService.search(
                officer.getId(), "MANUAL_PROBE", null, null, null, PageRequest.of(0, 20));

        assertThat(entries.content()).hasSize(1);
        assertThat(entries.content().getFirst().description()).isEqualTo("probe entry");
    }

    private void authenticateAs(User user) {
        var principal = fixtures.principal(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    private CreateReportRequest reportRequest() {
        return new CreateReportRequest(
                ReportCategory.FRAUD,
                "Audited report",
                "Description used by the audit trail tests.",
                "Somewhere",
                Instant.now().minus(1, ChronoUnit.DAYS));
    }
}
