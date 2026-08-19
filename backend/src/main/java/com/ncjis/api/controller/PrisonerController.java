package com.ncjis.api.controller;

import com.ncjis.dto.PageResponse;
import com.ncjis.dto.prison.PrisonDtos.CreateMovementRequest;
import com.ncjis.dto.prison.PrisonDtos.CreatePrisonerRequest;
import com.ncjis.dto.prison.PrisonDtos.PrisonerDTO;
import com.ncjis.dto.prison.PrisonDtos.PrisonerMovementDTO;
import com.ncjis.dto.prison.PrisonDtos.ReleasePrisonerRequest;
import com.ncjis.dto.prison.PrisonDtos.UpdatePrisonerRequest;
import com.ncjis.entity.enums.PrisonerStatus;
import com.ncjis.security.UserPrincipal;
import com.ncjis.service.PrisonerService;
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
 * Custody records.
 *
 * <p>Intake and release are administrative acts reserved to {@code PRISON_ADMIN};
 * a {@code PRISON_OFFICER} records day-to-day movements and reads the roll.
 */
@RestController
@RequestMapping("/api/prisoners")
@RequiredArgsConstructor
@Tag(name = "Prisoners")
public class PrisonerController {

    private static final String CUSTODY_ROLES = "hasAnyRole('PRISON_ADMIN','PRISON_OFFICER','SUPER_ADMIN')";
    private static final String ADMIN_ROLES = "hasAnyRole('PRISON_ADMIN','SUPER_ADMIN')";

    private final PrisonerService prisonerService;

    @PostMapping
    @PreAuthorize(ADMIN_ROLES)
    @Operation(summary = "Admit a prisoner, which also records the admission movement")
    public ResponseEntity<PrisonerDTO> create(
            @Valid @RequestBody CreatePrisonerRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.status(HttpStatus.CREATED).body(prisonerService.create(request, caller));
    }

    @GetMapping
    @PreAuthorize(CUSTODY_ROLES)
    @Operation(summary = "List custody records, optionally filtered")
    public ResponseEntity<PageResponse<PrisonerDTO>> list(
            @RequestParam(required = false) PrisonerStatus status,
            @RequestParam(required = false) String facility,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(prisonerService.findAll(status, facility, q, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize(CUSTODY_ROLES)
    @Operation(summary = "Fetch one custody record")
    public ResponseEntity<PrisonerDTO> get(@PathVariable UUID id) {
        return ResponseEntity.ok(prisonerService.findById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize(ADMIN_ROLES)
    @Operation(summary = "Update a custody record")
    public ResponseEntity<PrisonerDTO> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdatePrisonerRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(prisonerService.update(id, request, caller));
    }

    @GetMapping("/{id}/movements")
    @PreAuthorize(CUSTODY_ROLES)
    @Operation(summary = "Read the custody history")
    public ResponseEntity<List<PrisonerMovementDTO>> movements(@PathVariable UUID id) {
        return ResponseEntity.ok(prisonerService.findMovements(id));
    }

    @PostMapping("/{id}/movements")
    @PreAuthorize(CUSTODY_ROLES)
    @Operation(summary = "Record a movement, updating the prisoner's location and status")
    public ResponseEntity<PrisonerMovementDTO> addMovement(
            @PathVariable UUID id,
            @Valid @RequestBody CreateMovementRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.status(HttpStatus.CREATED).body(prisonerService.addMovement(id, request, caller));
    }

    @PutMapping("/{id}/release")
    @PreAuthorize(ADMIN_ROLES)
    @Operation(summary = "Release a prisoner at the end of their sentence")
    public ResponseEntity<PrisonerDTO> release(
            @PathVariable UUID id,
            @Valid @RequestBody ReleasePrisonerRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(prisonerService.release(id, request, caller));
    }
}
