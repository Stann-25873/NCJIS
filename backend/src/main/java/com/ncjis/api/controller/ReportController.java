package com.ncjis.api.controller;

import com.ncjis.dto.PageResponse;
import com.ncjis.dto.report.ReportDtos.CreateReportRequest;
import com.ncjis.dto.report.ReportDtos.ReportDTO;
import com.ncjis.dto.report.ReportDtos.UpdateReportRequest;
import com.ncjis.dto.report.ReportDtos.UpdateReportStatusRequest;
import com.ncjis.entity.enums.ReportCategory;
import com.ncjis.entity.enums.ReportStatus;
import com.ncjis.security.UserPrincipal;
import com.ncjis.service.ReportService;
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

import java.util.UUID;

/**
 * Incident reports.
 *
 * <p>{@code GET} is open to every authenticated role because the service narrows
 * the result set by role: a citizen receives only their own submissions. Filing is
 * restricted to citizens and administrators, and status changes to the police.
 */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
@Tag(name = "Reports")
public class ReportController {

    private final ReportService reportService;

    @PostMapping
    @PreAuthorize("hasAnyRole('CITIZEN','SUPER_ADMIN')")
    @Operation(summary = "File an incident report; the author is taken from the token")
    public ResponseEntity<ReportDTO> create(
            @Valid @RequestBody CreateReportRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reportService.create(request, caller));
    }

    @GetMapping
    @Operation(summary = "List reports visible to the caller")
    public ResponseEntity<PageResponse<ReportDTO>> list(
            @AuthenticationPrincipal UserPrincipal caller,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(reportService.findAll(caller, pageable));
    }

    @GetMapping("/search")
    @Operation(summary = "Search reports by free text, status and category")
    public ResponseEntity<PageResponse<ReportDTO>> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(required = false) ReportCategory category,
            @AuthenticationPrincipal UserPrincipal caller,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(reportService.search(q, status, category, caller, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Fetch one report")
    public ResponseEntity<ReportDTO> get(@PathVariable UUID id, @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(reportService.findById(id, caller));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('CITIZEN','SUPER_ADMIN')")
    @Operation(summary = "Correct a report that has not been acted upon yet")
    public ResponseEntity<ReportDTO> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateReportRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(reportService.update(id, request, caller));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('POLICE_OFFICER','INVESTIGATOR','SUPER_ADMIN')")
    @Operation(summary = "Move a report through the triage workflow")
    public ResponseEntity<ReportDTO> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateReportStatusRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(reportService.updateStatus(id, request, caller));
    }
}
