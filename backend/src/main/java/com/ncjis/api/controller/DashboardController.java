package com.ncjis.api.controller;

import com.ncjis.dto.common.CommonDtos.DashboardDTO;
import com.ncjis.security.UserPrincipal;
import com.ncjis.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Aggregated statistics, one endpoint per role family. */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboards")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/super-admin")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "System-wide statistics")
    public ResponseEntity<DashboardDTO> superAdmin() {
        return ResponseEntity.ok(dashboardService.superAdmin());
    }

    @GetMapping("/police")
    @PreAuthorize("hasAnyRole('POLICE_OFFICER','INVESTIGATOR','SUPER_ADMIN')")
    @Operation(summary = "Intake queue and investigation workload")
    public ResponseEntity<DashboardDTO> police(@AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(dashboardService.police(caller));
    }

    @GetMapping("/judicial")
    @PreAuthorize("hasAnyRole('JUDGE','PROSECUTOR','SUPER_ADMIN')")
    @Operation(summary = "Docket and hearing schedule")
    public ResponseEntity<DashboardDTO> judicial(@AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(dashboardService.judicial(caller));
    }

    @GetMapping("/prison")
    @PreAuthorize("hasAnyRole('PRISON_ADMIN','PRISON_OFFICER','SUPER_ADMIN')")
    @Operation(summary = "Population and occupancy by facility")
    public ResponseEntity<DashboardDTO> prison() {
        return ResponseEntity.ok(dashboardService.prison());
    }
}
