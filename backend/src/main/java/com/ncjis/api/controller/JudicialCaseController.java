package com.ncjis.api.controller;

import com.ncjis.dto.PageResponse;
import com.ncjis.dto.judicial.JudicialDtos.CourtDecisionDTO;
import com.ncjis.dto.judicial.JudicialDtos.CourtHearingDTO;
import com.ncjis.dto.judicial.JudicialDtos.CreateCaseRequest;
import com.ncjis.dto.judicial.JudicialDtos.CreateDecisionRequest;
import com.ncjis.dto.judicial.JudicialDtos.CreateHearingRequest;
import com.ncjis.dto.judicial.JudicialDtos.JudicialCaseDTO;
import com.ncjis.dto.judicial.JudicialDtos.UpdateCaseRequest;
import com.ncjis.entity.enums.CaseStatus;
import com.ncjis.security.UserPrincipal;
import com.ncjis.service.JudicialCaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Judicial cases, their hearings ("audiences") and their decisions.
 *
 * <p>The whole controller is reserved to magistrates and administrators; within
 * that, the service confines each magistrate to the cases they are attached to.
 */
@RestController
@RequestMapping("/api/cases")
@RequiredArgsConstructor
@Tag(name = "Judicial cases")
public class JudicialCaseController {

    private static final String BENCH_ROLES = "hasAnyRole('JUDGE','PROSECUTOR','SUPER_ADMIN')";

    private final JudicialCaseService judicialCaseService;

    @GetMapping
    @PreAuthorize(BENCH_ROLES)
    @Operation(summary = "List the cases the caller is entitled to see")
    public ResponseEntity<PageResponse<JudicialCaseDTO>> list(
            @RequestParam(required = false) CaseStatus status,
            @AuthenticationPrincipal UserPrincipal caller,
            @PageableDefault(size = 20, sort = "filedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(judicialCaseService.findAll(status, caller, pageable));
    }

    @PostMapping
    @PreAuthorize(BENCH_ROLES)
    @Operation(summary = "Open a case directly on an existing investigation")
    public ResponseEntity<JudicialCaseDTO> create(
            @Valid @RequestBody CreateCaseRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.status(HttpStatus.CREATED).body(judicialCaseService.create(request, caller));
    }

    @GetMapping("/{id}")
    @PreAuthorize(BENCH_ROLES)
    @Operation(summary = "Fetch one case")
    public ResponseEntity<JudicialCaseDTO> get(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(judicialCaseService.findById(id, caller));
    }

    @PutMapping("/{id}")
    @PreAuthorize(BENCH_ROLES)
    @Operation(summary = "Update a case and its assignments")
    public ResponseEntity<JudicialCaseDTO> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCaseRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(judicialCaseService.update(id, request, caller));
    }

    @GetMapping("/{id}/decisions")
    @PreAuthorize(BENCH_ROLES)
    @Operation(summary = "List the decisions issued on a case")
    public ResponseEntity<List<CourtDecisionDTO>> decisions(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(judicialCaseService.findDecisions(id, caller));
    }

    @PostMapping("/{id}/decisions")
    @PreAuthorize("hasAnyRole('JUDGE','SUPER_ADMIN')")
    @Operation(summary = "Issue a verdict, which closes the case")
    public ResponseEntity<CourtDecisionDTO> addDecision(
            @PathVariable UUID id,
            @Valid @RequestBody CreateDecisionRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.status(HttpStatus.CREATED).body(judicialCaseService.addDecision(id, request, caller));
    }

    @GetMapping("/{id}/audiences")
    @PreAuthorize(BENCH_ROLES)
    @Operation(summary = "List the hearings scheduled on a case")
    public ResponseEntity<List<CourtHearingDTO>> hearings(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(judicialCaseService.findHearings(id, caller));
    }

    @PostMapping("/{id}/audiences")
    @PreAuthorize(BENCH_ROLES)
    @Operation(summary = "Schedule a hearing")
    public ResponseEntity<CourtHearingDTO> addHearing(
            @PathVariable UUID id,
            @Valid @RequestBody CreateHearingRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.status(HttpStatus.CREATED).body(judicialCaseService.addHearing(id, request, caller));
    }
}
