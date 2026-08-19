package com.ncjis.api.controller;

import com.ncjis.dto.auth.AuthDtos.AuthResponse;
import com.ncjis.dto.auth.AuthDtos.ChangePasswordRequest;
import com.ncjis.dto.auth.AuthDtos.LoginRequest;
import com.ncjis.dto.auth.AuthDtos.MessageResponse;
import com.ncjis.dto.auth.AuthDtos.RegisterRequest;
import com.ncjis.dto.user.UserDTO;
import com.ncjis.security.UserPrincipal;
import com.ncjis.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Register a new citizen account and return a token")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Exchange credentials for a JWT")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/me")
    @Operation(summary = "Return the authenticated user")
    public ResponseEntity<UserDTO> me(@AuthenticationPrincipal UserPrincipal caller) {
        return ResponseEntity.ok(authService.currentUser(caller.getId()));
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke the presented token")
    public ResponseEntity<MessageResponse> logout(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        String token = header != null && header.startsWith("Bearer ") ? header.substring(7).trim() : null;
        authService.logout(token);
        return ResponseEntity.ok(new MessageResponse("Logged out"));
    }

    @PutMapping("/change-password")
    @Operation(summary = "Change the authenticated user's password")
    public ResponseEntity<MessageResponse> changePassword(
            @AuthenticationPrincipal UserPrincipal caller,
            @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(caller.getId(), request);
        return ResponseEntity.ok(new MessageResponse("Password updated"));
    }
}
