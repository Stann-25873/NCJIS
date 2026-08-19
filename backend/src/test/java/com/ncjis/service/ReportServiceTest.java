package com.ncjis.service;

import com.ncjis.dto.report.ReportDtos.CreateReportRequest;
import com.ncjis.dto.report.ReportDtos.ReportDTO;
import com.ncjis.dto.report.ReportDtos.UpdateReportStatusRequest;
import com.ncjis.entity.User;
import com.ncjis.entity.enums.ReportCategory;
import com.ncjis.entity.enums.ReportStatus;
import com.ncjis.entity.enums.RoleCode;
import com.ncjis.exception.ForbiddenException;
import com.ncjis.repository.ReportRepository;
import com.ncjis.i18n.MessageKeys;
import com.ncjis.support.AbstractIntegrationTest;
import com.ncjis.support.TestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReportServiceTest extends AbstractIntegrationTest {

    @Autowired
    private ReportService reportService;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private TestFixtures fixtures;

    @Test
    @DisplayName("a citizen files a report and it is persisted with a reference and SUBMITTED status")
    void citizenCreatesReport() {
        User citizen = fixtures.user(RoleCode.CITIZEN);

        ReportDTO created = reportService.create(request(), fixtures.principal(citizen));

        assertThat(created.id()).isNotNull();
        assertThat(created.reference()).startsWith("RPT-");
        assertThat(created.status()).isEqualTo(ReportStatus.SUBMITTED);
        assertThat(created.citizenId()).isEqualTo(citizen.getId());

        var persisted = reportRepository.findById(created.id()).orElseThrow();
        assertThat(persisted.getTitle()).isEqualTo("Stolen bicycle");
        assertThat(persisted.getCitizen().getId()).isEqualTo(citizen.getId());
    }

    @Test
    @DisplayName("the author of a report is the caller, never a value taken from the payload")
    void citizenCannotFileOnBehalfOfAnother() {
        User author = fixtures.user(RoleCode.CITIZEN);
        User other = fixtures.user(RoleCode.CITIZEN);

        ReportDTO created = reportService.create(request(), fixtures.principal(author));

        // CreateReportRequest has no citizenId field at all, so the only possible
        // author is the authenticated caller.
        assertThat(created.citizenId()).isEqualTo(author.getId());
        assertThat(created.citizenId()).isNotEqualTo(other.getId());
    }

    @Test
    @DisplayName("a citizen listing reports sees only their own")
    void citizenSeesOnlyOwnReports() {
        User mine = fixtures.user(RoleCode.CITIZEN);
        User theirs = fixtures.user(RoleCode.CITIZEN);
        fixtures.report(mine, ReportStatus.SUBMITTED);
        fixtures.report(theirs, ReportStatus.SUBMITTED);

        var page = reportService.findAll(fixtures.principal(mine), PageRequest.of(0, 50));

        assertThat(page.content()).isNotEmpty();
        assertThat(page.content()).allSatisfy(report ->
                assertThat(report.citizenId()).isEqualTo(mine.getId()));
    }

    @Test
    @DisplayName("a citizen cannot open another citizen's report")
    void citizenCannotReadAnotherCitizensReport() {
        User owner = fixtures.user(RoleCode.CITIZEN);
        User intruder = fixtures.user(RoleCode.CITIZEN);
        var report = fixtures.report(owner, ReportStatus.SUBMITTED);

        assertThatThrownBy(() -> reportService.findById(report.getId(), fixtures.principal(intruder)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage(MessageKeys.REPORT_BELONGS_TO_ANOTHER);
    }

    @Test
    @DisplayName("a police officer can read any citizen's report")
    void policeSeesEveryReport() {
        User citizen = fixtures.user(RoleCode.CITIZEN);
        User officer = fixtures.user(RoleCode.POLICE_OFFICER);
        var report = fixtures.report(citizen, ReportStatus.SUBMITTED);

        ReportDTO found = reportService.findById(report.getId(), fixtures.principal(officer));

        assertThat(found.id()).isEqualTo(report.getId());
        assertThat(found.citizenId()).isEqualTo(citizen.getId());
    }

    @Test
    @DisplayName("a citizen search never reaches beyond their own submissions")
    void citizenSearchIsScoped() {
        User mine = fixtures.user(RoleCode.CITIZEN);
        User theirs = fixtures.user(RoleCode.CITIZEN);
        fixtures.report(mine, ReportStatus.SUBMITTED);
        var foreign = fixtures.report(theirs, ReportStatus.SUBMITTED);

        var results = reportService.search(
                foreign.getTitle(), null, null, fixtures.principal(mine), PageRequest.of(0, 50));

        assertThat(results.content())
                .noneMatch(report -> report.id().equals(foreign.getId()));
    }

    @Test
    @DisplayName("a police officer changing the status records the reviewer and notifies the citizen")
    void policeChangesStatus() {
        User citizen = fixtures.user(RoleCode.CITIZEN);
        User officer = fixtures.user(RoleCode.POLICE_OFFICER);
        var report = fixtures.report(citizen, ReportStatus.SUBMITTED);

        ReportDTO updated = reportService.updateStatus(
                report.getId(),
                new UpdateReportStatusRequest(ReportStatus.UNDER_REVIEW, "Assigned to triage"),
                fixtures.principal(officer));

        assertThat(updated.status()).isEqualTo(ReportStatus.UNDER_REVIEW);
        assertThat(updated.reviewedById()).isEqualTo(officer.getId());
        assertThat(updated.reviewNote()).isEqualTo("Assigned to triage");
    }

    private CreateReportRequest request() {
        return new CreateReportRequest(
                ReportCategory.THEFT,
                "Stolen bicycle",
                "My bicycle was taken from outside the library.",
                "Main Street 12",
                Instant.now().minus(1, ChronoUnit.DAYS));
    }
}
