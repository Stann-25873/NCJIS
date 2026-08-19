package com.ncjis.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ncjis.entity.User;
import com.ncjis.entity.enums.ReportStatus;
import com.ncjis.entity.enums.RoleCode;
import com.ncjis.security.JwtProvider;
import com.ncjis.support.AbstractIntegrationTest;
import com.ncjis.support.TestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Walks the access matrix from the outside, over real HTTP with real tokens, so
 * that the {@code @PreAuthorize} rules are exercised as a client would meet them.
 */
@AutoConfigureMockMvc
class RbacAccessControlTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    private TestFixtures fixtures;

    @Test
    @DisplayName("a citizen may file a report")
    void citizenMayCreateReport() throws Exception {
        User citizen = fixtures.user(RoleCode.CITIZEN);

        mockMvc.perform(post("/api/reports")
                        .header("Authorization", bearer(citizen))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reportPayload()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.citizenId").value(citizen.getId().toString()));
    }

    @Test
    @DisplayName("a citizen may not open an investigation")
    void citizenMayNotCreateInvestigation() throws Exception {
        User citizen = fixtures.user(RoleCode.CITIZEN);
        User officer = fixtures.user(RoleCode.POLICE_OFFICER);
        var report = fixtures.report(citizen, ReportStatus.UNDER_REVIEW);

        mockMvc.perform(post("/api/investigations")
                        .header("Authorization", bearer(citizen))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "reportId", report.getId().toString(),
                                "title", "Attempted by a citizen"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        // The same call succeeds for a police officer, which shows the refusal above
        // was about the role and not about a malformed payload.
        mockMvc.perform(post("/api/investigations")
                        .header("Authorization", bearer(officer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "reportId", report.getId().toString(),
                                "title", "Opened by the police"))))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("a citizen may not list users")
    void citizenMayNotListUsers() throws Exception {
        User citizen = fixtures.user(RoleCode.CITIZEN);

        mockMvc.perform(get("/api/users").header("Authorization", bearer(citizen)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("only a super administrator reads the audit trail")
    void auditTrailIsAdminOnly() throws Exception {
        User admin = fixtures.user(RoleCode.SUPER_ADMIN);
        User officer = fixtures.user(RoleCode.POLICE_OFFICER);

        mockMvc.perform(get("/api/audit-logs").header("Authorization", bearer(admin)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/audit-logs").header("Authorization", bearer(officer)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("a police officer may not admit a prisoner, a prison administrator may")
    void prisonerIntakeIsPrisonOnly() throws Exception {
        User officer = fixtures.user(RoleCode.POLICE_OFFICER);
        User prisonAdmin = fixtures.user(RoleCode.PRISON_ADMIN);

        String payload = objectMapper.writeValueAsString(Map.of(
                "firstName", "John",
                "lastName", "Doe",
                "sentenceStart", "2026-01-05",
                "facility", "Central Prison"));

        mockMvc.perform(post("/api/prisoners")
                        .header("Authorization", bearer(officer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/prisoners")
                        .header("Authorization", bearer(prisonAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("INCARCERATED"));
    }

    @Test
    @DisplayName("each dashboard is reachable only by the roles it serves")
    void dashboardsAreScopedByRole() throws Exception {
        User admin = fixtures.user(RoleCode.SUPER_ADMIN);
        User officer = fixtures.user(RoleCode.POLICE_OFFICER);
        User judge = fixtures.user(RoleCode.JUDGE);

        mockMvc.perform(get("/api/dashboard/super-admin").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scope").value("SUPER_ADMIN"));

        mockMvc.perform(get("/api/dashboard/super-admin").header("Authorization", bearer(officer)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/dashboard/police").header("Authorization", bearer(officer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scope").value("POLICE"));

        mockMvc.perform(get("/api/dashboard/judicial").header("Authorization", bearer(judge)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scope").value("JUDICIAL"));

        mockMvc.perform(get("/api/dashboard/prison").header("Authorization", bearer(judge)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("an unknown route answers with the standard error envelope, not an HTML page")
    void unknownRouteReturnsJsonError() throws Exception {
        User admin = fixtures.user(RoleCode.SUPER_ADMIN);

        mockMvc.perform(get("/api/does-not-exist").header("Authorization", bearer(admin)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(404));
    }

    private String bearer(User user) {
        return "Bearer " + jwtProvider.generateToken(fixtures.principal(user));
    }

    private String reportPayload() throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "category", "THEFT",
                "title", "Access control test report",
                "description", "Filed while walking the access matrix.",
                "location", "Test City",
                "dateIncident", Instant.now().minus(1, ChronoUnit.DAYS).toString()));
    }
}
