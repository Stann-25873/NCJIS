package com.ncjis.api.controller;

import com.ncjis.dto.PageResponse;
import com.ncjis.dto.common.CommonDtos.AuditLogDTO;
import com.ncjis.service.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

/**
 * The audit trail. Reserved to {@code SUPER_ADMIN}: it is the record that makes
 * every other role accountable, so no other role may read — let alone alter — it.
 * There is no write endpoint; entries are produced by the services themselves.
 */
@RestController
@RequestMapping("/api/audit-logs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
@Tag(name = "Audit logs")
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    @Operation(summary = "Search the audit trail")
    public ResponseEntity<PageResponse<AuditLogDTO>> list(
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @PageableDefault(size = 50, sort = "occurredAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(auditLogService.search(userId, action, entityType, from, to, pageable));
    }

    @GetMapping("/entity/{entityType}/{entityId}")
    @Operation(summary = "Full history of one record")
    public ResponseEntity<PageResponse<AuditLogDTO>> forEntity(
            @PathVariable String entityType,
            @PathVariable UUID entityId,
            @PageableDefault(size = 50, sort = "occurredAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(auditLogService.findForEntity(entityType, entityId, pageable));
    }
}
