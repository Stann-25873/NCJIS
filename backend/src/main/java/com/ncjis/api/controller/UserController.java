package com.ncjis.api.controller;

import com.ncjis.dto.PageResponse;
import com.ncjis.dto.user.UserDTO;
import com.ncjis.dto.user.UserDtos.CreateUserRequest;
import com.ncjis.dto.user.UserDtos.UpdateRolesRequest;
import com.ncjis.dto.user.UserDtos.UpdateUserRequest;
import com.ncjis.entity.enums.RoleCode;
import com.ncjis.security.UserPrincipal;
import com.ncjis.service.UserService;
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
import org.springframework.web.bind.annotation.DeleteMapping;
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
 * User administration. Account management is an administrator-only surface, with
 * one deliberate exception: {@code GET /api/users/by-role} is also open to the
 * roles that need to pick an assignee (police naming an investigator, a prosecutor
 * naming a judge).
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "Users")
public class UserController {

    private final UserService userService;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "List users")
    public ResponseEntity<PageResponse<UserDTO>> list(
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "lastName", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(userService.findAll(search, pageable));
    }

    @GetMapping("/by-role")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','POLICE_OFFICER','INVESTIGATOR','PROSECUTOR','JUDGE','PRISON_ADMIN')")
    @Operation(summary = "List the users holding a given role, to populate assignment pickers")
    public ResponseEntity<List<UserDTO>> byRole(@RequestParam RoleCode role) {
        return ResponseEntity.ok(userService.findByRole(role));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Create a staff account with explicit roles")
    public ResponseEntity<UserDTO> create(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.create(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or #id == authentication.principal.id")
    @Operation(summary = "Fetch one user")
    public ResponseEntity<UserDTO> get(@PathVariable UUID id) {
        return ResponseEntity.ok(userService.findById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or #id == authentication.principal.id")
    @Operation(summary = "Update a user profile")
    public ResponseEntity<UserDTO> update(@PathVariable UUID id, @Valid @RequestBody UpdateUserRequest request) {
        return ResponseEntity.ok(userService.update(id, request));
    }

    @PutMapping("/{id}/roles")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Replace a user's role set")
    public ResponseEntity<UserDTO> updateRoles(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRolesRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(userService.updateRoles(id, request, caller));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Deactivate a user; records referencing them are preserved")
    public ResponseEntity<Void> deactivate(@PathVariable UUID id, @AuthenticationPrincipal UserPrincipal caller) {
        userService.deactivate(id, caller);
        return ResponseEntity.noContent().build();
    }
}
