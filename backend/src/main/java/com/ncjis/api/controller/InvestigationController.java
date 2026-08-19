package com.ncjis.api.controller;

import com.ncjis.dto.PageResponse;
import com.ncjis.dto.investigation.InvestigationDtos.AddParticipantRequest;
import com.ncjis.dto.investigation.InvestigationDtos.AssignInvestigatorRequest;
import com.ncjis.dto.investigation.InvestigationDtos.CreateEvidenceRequest;
import com.ncjis.dto.investigation.InvestigationDtos.CreateInterrogationRequest;
import com.ncjis.dto.investigation.InvestigationDtos.CreateInvestigationRequest;
import com.ncjis.dto.investigation.InvestigationDtos.CreateSuspectRequest;
import com.ncjis.dto.investigation.InvestigationDtos.CreateVictimRequest;
import com.ncjis.dto.investigation.InvestigationDtos.CreateWitnessRequest;
import com.ncjis.dto.investigation.InvestigationDtos.EvidenceDTO;
import com.ncjis.dto.investigation.InvestigationDtos.InterrogationDTO;
import com.ncjis.dto.investigation.InvestigationDtos.InvestigationDTO;
import com.ncjis.dto.investigation.InvestigationDtos.ParticipantDTO;
import com.ncjis.dto.investigation.InvestigationDtos.PersonDTO;
import com.ncjis.dto.investigation.InvestigationDtos.TransferRequest;
import com.ncjis.dto.investigation.InvestigationDtos.UpdateInvestigationRequest;
import com.ncjis.dto.judicial.JudicialDtos.JudicialCaseDTO;
import com.ncjis.entity.enums.InvestigationStatus;
import com.ncjis.security.UserPrincipal;
import com.ncjis.service.InvestigationService;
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
 * Police investigations and their sub-resources.
 *
 * <p>Opening and assigning are command decisions reserved to police officers.
 * Recording what was found — suspects, evidence, interrogations — is the daily work
 * of the assigned investigators, so those endpoints also admit {@code INVESTIGATOR};
 * the service then checks that the caller is actually on that team.
 */
@RestController
@RequestMapping("/api/investigations")
@RequiredArgsConstructor
@Tag(name = "Investigations")
public class InvestigationController {

    private static final String CASEWORK_ROLES =
            "hasAnyRole('POLICE_OFFICER','INVESTIGATOR','SUPER_ADMIN')";

    private final InvestigationService investigationService;

    @PostMapping
    @PreAuthorize("hasAnyRole('POLICE_OFFICER','SUPER_ADMIN')")
    @Operation(summary = "Open an investigation on a report")
    public ResponseEntity<InvestigationDTO> create(
            @Valid @RequestBody CreateInvestigationRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.status(HttpStatus.CREATED).body(investigationService.create(request, caller));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('POLICE_OFFICER','INVESTIGATOR','PROSECUTOR','JUDGE','SUPER_ADMIN')")
    @Operation(summary = "List investigations visible to the caller")
    public ResponseEntity<PageResponse<InvestigationDTO>> list(
            @RequestParam(required = false) InvestigationStatus status,
            @AuthenticationPrincipal UserPrincipal caller,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(investigationService.findAll(status, caller, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('POLICE_OFFICER','INVESTIGATOR','PROSECUTOR','JUDGE','SUPER_ADMIN')")
    @Operation(summary = "Fetch one investigation")
    public ResponseEntity<InvestigationDTO> get(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(investigationService.findById(id, caller));
    }

    @PutMapping("/{id}")
    @PreAuthorize(CASEWORK_ROLES)
    @Operation(summary = "Update an investigation and its status")
    public ResponseEntity<InvestigationDTO> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateInvestigationRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(investigationService.update(id, request, caller));
    }

    @PutMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('POLICE_OFFICER','SUPER_ADMIN')")
    @Operation(summary = "Name the lead investigator")
    public ResponseEntity<InvestigationDTO> assign(
            @PathVariable UUID id,
            @Valid @RequestBody AssignInvestigatorRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(investigationService.assignLead(id, request, caller));
    }

    @PutMapping("/{id}/transfer")
    @PreAuthorize("hasAnyRole('POLICE_OFFICER','SUPER_ADMIN')")
    @Operation(summary = "Hand the investigation to the judiciary, creating the case")
    public ResponseEntity<JudicialCaseDTO> transfer(
            @PathVariable UUID id,
            @Valid @RequestBody TransferRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(investigationService.transferToJudiciary(id, request, caller));
    }

    // --- team ---------------------------------------------------------

    @GetMapping("/{id}/participants")
    @PreAuthorize(CASEWORK_ROLES)
    @Operation(summary = "List the investigation team")
    public ResponseEntity<List<ParticipantDTO>> participants(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(investigationService.findParticipants(id, caller));
    }

    @PostMapping("/{id}/participants")
    @PreAuthorize("hasAnyRole('POLICE_OFFICER','SUPER_ADMIN')")
    @Operation(summary = "Add an officer to the investigation team")
    public ResponseEntity<ParticipantDTO> addParticipant(
            @PathVariable UUID id,
            @Valid @RequestBody AddParticipantRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(investigationService.addParticipant(id, request, caller));
    }

    // --- people -------------------------------------------------------

    @GetMapping("/{id}/suspects")
    @PreAuthorize(CASEWORK_ROLES)
    @Operation(summary = "List suspects")
    public ResponseEntity<List<PersonDTO>> suspects(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(investigationService.findSuspects(id, caller));
    }

    @PostMapping("/{id}/suspects")
    @PreAuthorize(CASEWORK_ROLES)
    @Operation(summary = "Record a suspect")
    public ResponseEntity<PersonDTO> addSuspect(
            @PathVariable UUID id,
            @Valid @RequestBody CreateSuspectRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.status(HttpStatus.CREATED).body(investigationService.addSuspect(id, request, caller));
    }

    @GetMapping("/{id}/victims")
    @PreAuthorize(CASEWORK_ROLES)
    @Operation(summary = "List victims")
    public ResponseEntity<List<PersonDTO>> victims(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(investigationService.findVictims(id, caller));
    }

    @PostMapping("/{id}/victims")
    @PreAuthorize(CASEWORK_ROLES)
    @Operation(summary = "Record a victim")
    public ResponseEntity<PersonDTO> addVictim(
            @PathVariable UUID id,
            @Valid @RequestBody CreateVictimRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.status(HttpStatus.CREATED).body(investigationService.addVictim(id, request, caller));
    }

    @GetMapping("/{id}/witnesses")
    @PreAuthorize(CASEWORK_ROLES)
    @Operation(summary = "List witnesses")
    public ResponseEntity<List<PersonDTO>> witnesses(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(investigationService.findWitnesses(id, caller));
    }

    @PostMapping("/{id}/witnesses")
    @PreAuthorize(CASEWORK_ROLES)
    @Operation(summary = "Record a witness statement")
    public ResponseEntity<PersonDTO> addWitness(
            @PathVariable UUID id,
            @Valid @RequestBody CreateWitnessRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.status(HttpStatus.CREATED).body(investigationService.addWitness(id, request, caller));
    }

    // --- evidence and interrogations ----------------------------------

    @GetMapping("/{id}/evidence")
    @PreAuthorize(CASEWORK_ROLES)
    @Operation(summary = "List evidence")
    public ResponseEntity<List<EvidenceDTO>> evidence(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(investigationService.findEvidence(id, caller));
    }

    @PostMapping("/{id}/evidence")
    @PreAuthorize(CASEWORK_ROLES)
    @Operation(summary = "Register a piece of evidence")
    public ResponseEntity<EvidenceDTO> addEvidence(
            @PathVariable UUID id,
            @Valid @RequestBody CreateEvidenceRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.status(HttpStatus.CREATED).body(investigationService.addEvidence(id, request, caller));
    }

    @GetMapping("/{id}/interrogations")
    @PreAuthorize(CASEWORK_ROLES)
    @Operation(summary = "List interrogations")
    public ResponseEntity<List<InterrogationDTO>> interrogations(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(investigationService.findInterrogations(id, caller));
    }

    @PostMapping("/{id}/interrogations")
    @PreAuthorize(CASEWORK_ROLES)
    @Operation(summary = "Record an interrogation")
    public ResponseEntity<InterrogationDTO> addInterrogation(
            @PathVariable UUID id,
            @Valid @RequestBody CreateInterrogationRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(investigationService.addInterrogation(id, request, caller));
    }
}
