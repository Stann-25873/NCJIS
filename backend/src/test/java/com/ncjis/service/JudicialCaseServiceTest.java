package com.ncjis.service;

import com.ncjis.dto.investigation.InvestigationDtos.TransferRequest;
import com.ncjis.dto.judicial.JudicialDtos.CreateDecisionRequest;
import com.ncjis.dto.judicial.JudicialDtos.JudicialCaseDTO;
import com.ncjis.entity.User;
import com.ncjis.entity.enums.CaseStatus;
import com.ncjis.entity.enums.InvestigationStatus;
import com.ncjis.entity.enums.ReportStatus;
import com.ncjis.entity.enums.RoleCode;
import com.ncjis.entity.enums.SentenceType;
import com.ncjis.exception.BusinessRuleException;
import com.ncjis.exception.ForbiddenException;
import com.ncjis.repository.InvestigationRepository;
import com.ncjis.i18n.MessageKeys;
import com.ncjis.support.AbstractIntegrationTest;
import com.ncjis.support.TestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JudicialCaseServiceTest extends AbstractIntegrationTest {

    @Autowired
    private InvestigationService investigationService;

    @Autowired
    private JudicialCaseService judicialCaseService;

    @Autowired
    private InvestigationRepository investigationRepository;

    @Autowired
    private TestFixtures fixtures;

    @Test
    @DisplayName("transferring an investigation creates the judicial case and closes the police file")
    void transferCreatesCase() {
        User citizen = fixtures.user(RoleCode.CITIZEN);
        User officer = fixtures.user(RoleCode.POLICE_OFFICER);
        User judge = fixtures.user(RoleCode.JUDGE);
        User prosecutor = fixtures.user(RoleCode.PROSECUTOR);

        var report = fixtures.report(citizen, ReportStatus.IN_INVESTIGATION);
        var investigation = fixtures.investigation(report, officer, officer, InvestigationStatus.IN_PROGRESS);
        fixtures.evidence(investigation, officer);

        JudicialCaseDTO created = investigationService.transferToJudiciary(
                investigation.getId(),
                new TransferRequest("The People v. Doe", "Ready for prosecution",
                        prosecutor.getId(), judge.getId()),
                fixtures.principal(officer));

        assertThat(created.reference()).startsWith("CAS-");
        assertThat(created.status()).isEqualTo(CaseStatus.FILED);
        assertThat(created.investigationId()).isEqualTo(investigation.getId());
        assertThat(created.judgeId()).isEqualTo(judge.getId());
        assertThat(created.prosecutorId()).isEqualTo(prosecutor.getId());

        assertThat(investigationRepository.findById(investigation.getId()).orElseThrow().getStatus())
                .isEqualTo(InvestigationStatus.TRANSFERRED);
    }

    @Test
    @DisplayName("an investigation with no evidence on file cannot be transferred")
    void transferRequiresEvidence() {
        User citizen = fixtures.user(RoleCode.CITIZEN);
        User officer = fixtures.user(RoleCode.POLICE_OFFICER);
        var report = fixtures.report(citizen, ReportStatus.IN_INVESTIGATION);
        var investigation = fixtures.investigation(report, officer, officer, InvestigationStatus.IN_PROGRESS);

        assertThatThrownBy(() -> investigationService.transferToJudiciary(
                investigation.getId(),
                new TransferRequest(null, null, null, null),
                fixtures.principal(officer)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage(MessageKeys.INVESTIGATION_NO_EVIDENCE);
    }

    @Test
    @DisplayName("an investigation cannot be transferred twice")
    void transferIsOneWay() {
        var context = transferredCase();

        assertThatThrownBy(() -> investigationService.transferToJudiciary(
                context.investigationId(),
                new TransferRequest(null, null, null, null),
                fixtures.principal(context.officer())))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage(MessageKeys.INVESTIGATION_ALREADY_TRANSFERRED);
    }

    @Test
    @DisplayName("a judge reads the cases assigned to them")
    void judgeReadsOwnCase() {
        var context = transferredCase();

        JudicialCaseDTO found = judicialCaseService.findById(
                context.caseId(), fixtures.principal(context.judge()));

        assertThat(found.id()).isEqualTo(context.caseId());
    }

    @Test
    @DisplayName("a judge cannot open a case they are not assigned to")
    void judgeCannotReadUnassignedCase() {
        var context = transferredCase();
        User otherJudge = fixtures.user(RoleCode.JUDGE);

        assertThatThrownBy(() ->
                judicialCaseService.findById(context.caseId(), fixtures.principal(otherJudge)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage(MessageKeys.CASE_NOT_ASSIGNED);
    }

    @Test
    @DisplayName("listing cases returns only those the magistrate is attached to")
    void judgeListsOnlyOwnCases() {
        var context = transferredCase();
        User otherJudge = fixtures.user(RoleCode.JUDGE);

        var mine = judicialCaseService.findAll(null, fixtures.principal(context.judge()), PageRequest.of(0, 50));
        var theirs = judicialCaseService.findAll(null, fixtures.principal(otherJudge), PageRequest.of(0, 50));

        assertThat(mine.content()).anyMatch(item -> item.id().equals(context.caseId()));
        assertThat(theirs.content()).noneMatch(item -> item.id().equals(context.caseId()));
    }

    @Test
    @DisplayName("a judge issuing a verdict closes the case")
    void decisionClosesCase() {
        var context = transferredCase();

        var decision = judicialCaseService.addDecision(
                context.caseId(),
                new CreateDecisionRequest(SentenceType.IMPRISONMENT, 24, null, null, "Guilty on all counts"),
                fixtures.principal(context.judge()));

        assertThat(decision.sentenceType()).isEqualTo(SentenceType.IMPRISONMENT);
        assertThat(decision.sentenceLengthMonths()).isEqualTo(24);

        var reloaded = judicialCaseService.findById(context.caseId(), fixtures.principal(context.judge()));
        assertThat(reloaded.status()).isEqualTo(CaseStatus.DECIDED);
        assertThat(reloaded.closedAt()).isNotNull();
    }

    @Test
    @DisplayName("a custodial sentence must state its length")
    void custodialSentenceNeedsLength() {
        var context = transferredCase();

        assertThatThrownBy(() -> judicialCaseService.addDecision(
                context.caseId(),
                new CreateDecisionRequest(SentenceType.IMPRISONMENT, null, null, null, null),
                fixtures.principal(context.judge())))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage(MessageKeys.CASE_CUSTODIAL_NEEDS_LENGTH);
    }

    @Test
    @DisplayName("a prosecutor may read the case but may not issue the verdict")
    void prosecutorCannotDecide() {
        var context = transferredCase();

        assertThat(judicialCaseService.findById(context.caseId(), fixtures.principal(context.prosecutor())))
                .isNotNull();

        assertThatThrownBy(() -> judicialCaseService.addDecision(
                context.caseId(),
                new CreateDecisionRequest(SentenceType.FINE, null, null, null, null),
                fixtures.principal(context.prosecutor())))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage(MessageKeys.CASE_DECISION_JUDGE_ONLY);
    }

    /** Builds a full report -> investigation -> transferred case chain. */
    private TransferredCase transferredCase() {
        User citizen = fixtures.user(RoleCode.CITIZEN);
        User officer = fixtures.user(RoleCode.POLICE_OFFICER);
        User judge = fixtures.user(RoleCode.JUDGE);
        User prosecutor = fixtures.user(RoleCode.PROSECUTOR);

        var report = fixtures.report(citizen, ReportStatus.IN_INVESTIGATION);
        var investigation = fixtures.investigation(report, officer, officer, InvestigationStatus.IN_PROGRESS);
        fixtures.evidence(investigation, officer);

        JudicialCaseDTO judicialCase = investigationService.transferToJudiciary(
                investigation.getId(),
                new TransferRequest("Case under test", "Summary", prosecutor.getId(), judge.getId()),
                fixtures.principal(officer));

        return new TransferredCase(
                investigation.getId(), judicialCase.id(), officer, judge, prosecutor);
    }

    private record TransferredCase(
            java.util.UUID investigationId,
            java.util.UUID caseId,
            User officer,
            User judge,
            User prosecutor) {
    }
}
