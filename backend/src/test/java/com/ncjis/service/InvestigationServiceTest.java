package com.ncjis.service;

import com.ncjis.dto.investigation.InvestigationDtos.AssignInvestigatorRequest;
import com.ncjis.dto.investigation.InvestigationDtos.CreateInvestigationRequest;
import com.ncjis.dto.investigation.InvestigationDtos.InvestigationDTO;
import com.ncjis.dto.investigation.InvestigationDtos.UpdateInvestigationRequest;
import com.ncjis.entity.User;
import com.ncjis.entity.enums.InvestigationStatus;
import com.ncjis.entity.enums.ReportStatus;
import com.ncjis.entity.enums.RoleCode;
import com.ncjis.exception.BusinessRuleException;
import com.ncjis.exception.DuplicateResourceException;
import com.ncjis.exception.ForbiddenException;
import com.ncjis.repository.ReportRepository;
import com.ncjis.i18n.MessageKeys;
import com.ncjis.support.AbstractIntegrationTest;
import com.ncjis.support.TestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InvestigationServiceTest extends AbstractIntegrationTest {

    @Autowired
    private InvestigationService investigationService;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private TestFixtures fixtures;

    @Test
    @DisplayName("a police officer opens an investigation, which moves the report to IN_INVESTIGATION")
    void policeCreatesInvestigation() {
        User citizen = fixtures.user(RoleCode.CITIZEN);
        User officer = fixtures.user(RoleCode.POLICE_OFFICER);
        var report = fixtures.report(citizen, ReportStatus.UNDER_REVIEW);

        InvestigationDTO created = investigationService.create(
                new CreateInvestigationRequest(report.getId(), "Bicycle theft ring", "Initial leads", null),
                fixtures.principal(officer));

        assertThat(created.id()).isNotNull();
        assertThat(created.reference()).startsWith("INV-");
        assertThat(created.status()).isEqualTo(InvestigationStatus.OPEN);
        assertThat(created.reportId()).isEqualTo(report.getId());

        assertThat(reportRepository.findById(report.getId()).orElseThrow().getStatus())
                .isEqualTo(ReportStatus.IN_INVESTIGATION);
    }

    @Test
    @DisplayName("a second investigation cannot be opened on the same report")
    void oneInvestigationPerReport() {
        User citizen = fixtures.user(RoleCode.CITIZEN);
        User officer = fixtures.user(RoleCode.POLICE_OFFICER);
        var report = fixtures.report(citizen, ReportStatus.UNDER_REVIEW);
        var request = new CreateInvestigationRequest(report.getId(), "First", null, null);

        investigationService.create(request, fixtures.principal(officer));

        assertThatThrownBy(() -> investigationService.create(request, fixtures.principal(officer)))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    @DisplayName("a rejected report cannot be investigated")
    void rejectedReportCannotBeInvestigated() {
        User citizen = fixtures.user(RoleCode.CITIZEN);
        User officer = fixtures.user(RoleCode.POLICE_OFFICER);
        var report = fixtures.report(citizen, ReportStatus.REJECTED);

        assertThatThrownBy(() -> investigationService.create(
                new CreateInvestigationRequest(report.getId(), "Should fail", null, null),
                fixtures.principal(officer)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage(MessageKeys.INVESTIGATION_REPORT_REJECTED);
    }

    @Test
    @DisplayName("assigning an investigator adds them to the team and starts the investigation")
    void assignInvestigator() {
        User citizen = fixtures.user(RoleCode.CITIZEN);
        User officer = fixtures.user(RoleCode.POLICE_OFFICER);
        User investigator = fixtures.user(RoleCode.INVESTIGATOR);
        var report = fixtures.report(citizen, ReportStatus.UNDER_REVIEW);
        var investigation = fixtures.investigation(report, officer, null, InvestigationStatus.OPEN);

        InvestigationDTO assigned = investigationService.assignLead(
                investigation.getId(),
                new AssignInvestigatorRequest(investigator.getId()),
                fixtures.principal(officer));

        assertThat(assigned.leadInvestigatorId()).isEqualTo(investigator.getId());
        assertThat(assigned.status()).isEqualTo(InvestigationStatus.IN_PROGRESS);
        assertThat(investigationService.findParticipants(investigation.getId(), fixtures.principal(officer)))
                .anySatisfy(participant -> assertThat(participant.userId()).isEqualTo(investigator.getId()));
    }

    @Test
    @DisplayName("a user who is not police or investigator cannot be assigned to an investigation")
    void cannotAssignNonPolice() {
        User citizen = fixtures.user(RoleCode.CITIZEN);
        User officer = fixtures.user(RoleCode.POLICE_OFFICER);
        User judge = fixtures.user(RoleCode.JUDGE);
        var report = fixtures.report(citizen, ReportStatus.UNDER_REVIEW);
        var investigation = fixtures.investigation(report, officer, null, InvestigationStatus.OPEN);

        assertThatThrownBy(() -> investigationService.assignLead(
                investigation.getId(),
                new AssignInvestigatorRequest(judge.getId()),
                fixtures.principal(officer)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage(MessageKeys.INVESTIGATION_NOT_ELIGIBLE);
    }

    @Test
    @DisplayName("an investigation moves through its statuses and records when it closed")
    void statusChanges() {
        User citizen = fixtures.user(RoleCode.CITIZEN);
        User officer = fixtures.user(RoleCode.POLICE_OFFICER);
        var report = fixtures.report(citizen, ReportStatus.UNDER_REVIEW);
        var investigation = fixtures.investigation(report, officer, null, InvestigationStatus.OPEN);

        InvestigationDTO inProgress = investigationService.update(
                investigation.getId(),
                new UpdateInvestigationRequest("Updated title", "More detail", InvestigationStatus.IN_PROGRESS),
                fixtures.principal(officer));
        assertThat(inProgress.status()).isEqualTo(InvestigationStatus.IN_PROGRESS);
        assertThat(inProgress.closedAt()).isNull();

        InvestigationDTO closed = investigationService.update(
                investigation.getId(),
                new UpdateInvestigationRequest("Updated title", "Concluded", InvestigationStatus.CLOSED),
                fixtures.principal(officer));
        assertThat(closed.status()).isEqualTo(InvestigationStatus.CLOSED);
        assertThat(closed.closedAt()).isNotNull();
    }

    @Test
    @DisplayName("opening an investigation tells the citizen their report is being looked at")
    void openingNotifiesTheCitizen() {
        User citizen = fixtures.user(RoleCode.CITIZEN);
        User officer = fixtures.user(RoleCode.POLICE_OFFICER);
        var report = fixtures.report(citizen, ReportStatus.UNDER_REVIEW);

        investigationService.create(
                new CreateInvestigationRequest(report.getId(), "Enquiry", null, null),
                fixtures.principal(officer));

        var inbox = notificationService.findForUser(citizen.getId(), true, PageRequest.of(0, 10));

        assertThat(inbox.content())
                .as("the citizen should be told their report moved to IN_INVESTIGATION")
                .anySatisfy(notification -> {
                    assertThat(notification.entityId()).isEqualTo(report.getId());
                    assertThat(notification.message()).contains(report.getReference());
                    assertThat(notification.message()).contains("IN_INVESTIGATION");
                });
    }

    @Test
    @DisplayName("an investigator not on the team cannot read the file")
    void outsiderCannotReadInvestigation() {
        User citizen = fixtures.user(RoleCode.CITIZEN);
        User officer = fixtures.user(RoleCode.POLICE_OFFICER);
        User outsider = fixtures.user(RoleCode.INVESTIGATOR);
        var report = fixtures.report(citizen, ReportStatus.UNDER_REVIEW);
        var investigation = fixtures.investigation(report, officer, null, InvestigationStatus.OPEN);

        assertThatThrownBy(() ->
                investigationService.findById(investigation.getId(), fixtures.principal(outsider)))
                .isInstanceOf(ForbiddenException.class);
    }
}
