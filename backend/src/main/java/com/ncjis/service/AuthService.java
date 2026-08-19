package com.ncjis.service;

import com.ncjis.dto.auth.AuthDtos.AuthResponse;
import com.ncjis.dto.auth.AuthDtos.ChangePasswordRequest;
import com.ncjis.dto.auth.AuthDtos.LoginRequest;
import com.ncjis.dto.auth.AuthDtos.RegisterRequest;
import com.ncjis.dto.user.UserDTO;
import com.ncjis.entity.Role;
import com.ncjis.entity.User;
import com.ncjis.entity.enums.RoleCode;
import com.ncjis.exception.BusinessRuleException;
import com.ncjis.exception.DuplicateResourceException;
import com.ncjis.exception.ResourceNotFoundException;
import com.ncjis.exception.UnauthorizedException;
import com.ncjis.i18n.MessageKeys;
import com.ncjis.mapper.UserMapper;
import com.ncjis.repository.RoleRepository;
import com.ncjis.repository.UserRepository;
import com.ncjis.security.JwtProvider;
import com.ncjis.security.TokenBlacklist;
import com.ncjis.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.UUID;

/**
 * Registration, login, logout and password changes.
 *
 * <p>Self-service registration always produces a {@code CITIZEN}. Staff accounts
 * carry authority over other people's records, so they are created deliberately by
 * an administrator through {@code POST /api/users}.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtProvider jwtProvider;
    private final TokenBlacklist tokenBlacklist;
    private final UserMapper userMapper;
    private final AuditLogService auditLogService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = UserService.normaliseEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException(MessageKeys.AUTH_EMAIL_TAKEN, email);
        }

        Role citizenRole = roleRepository.findByCode(RoleCode.CITIZEN)
                .orElseThrow(() -> new IllegalStateException("The CITIZEN role is missing from the role catalogue"));

        User user = userRepository.save(User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .firstName(request.firstName().trim())
                .lastName(request.lastName().trim())
                .phone(request.phone())
                .enabled(true)
                .roles(new LinkedHashSet<>(java.util.Set.of(citizenRole)))
                .build());

        auditLogService.record("USER_REGISTERED", "User", user.getId(), "Self-registration of " + email);
        return issueToken(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = UserService.normaliseEmail(request.email());
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.password()));
        } catch (DisabledException ex) {
            throw new UnauthorizedException(MessageKeys.AUTH_ACCOUNT_DISABLED);
        } catch (AuthenticationException ex) {
            log.debug("Failed login attempt for {}", email);
            throw new UnauthorizedException(MessageKeys.AUTH_INVALID_CREDENTIALS);
        }

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UnauthorizedException(MessageKeys.AUTH_INVALID_CREDENTIALS));

        auditLogService.record("USER_LOGIN", "User", user.getId(), "Successful login of " + email);
        return issueToken(user);
    }

    /**
     * Revokes the presented token until its own expiry. JWTs cannot be recalled, so
     * a logout is only meaningful if the server remembers the token it must refuse.
     */
    public void logout(String token) {
        if (token == null || !jwtProvider.validateToken(token)) {
            return;
        }
        tokenBlacklist.revoke(token, jwtProvider.extractExpiration(token));
        auditLogService.record("USER_LOGOUT", "User", jwtProvider.extractUserId(token), "Token revoked on logout");
    }

    @Transactional(readOnly = true)
    public UserDTO currentUser(UUID userId) {
        return userRepository.findById(userId)
                .map(userMapper::toDto)
                .orElseThrow(() -> ResourceNotFoundException.of("User", userId));
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", userId));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException(MessageKeys.AUTH_CURRENT_PASSWORD_WRONG);
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BusinessRuleException(MessageKeys.AUTH_PASSWORD_MUST_DIFFER);
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        auditLogService.record("PASSWORD_CHANGED", "User", userId, "Password changed for " + user.getEmail());
    }

    private AuthResponse issueToken(User user) {
        UserPrincipal principal = UserPrincipal.from(user);
        String token = jwtProvider.generateToken(principal);
        return AuthResponse.bearer(token, jwtProvider.getExpirationMillis() / 1000, userMapper.toDto(user));
    }
}
