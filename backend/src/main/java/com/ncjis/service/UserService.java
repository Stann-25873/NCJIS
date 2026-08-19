package com.ncjis.service;

import com.ncjis.dto.PageResponse;
import com.ncjis.dto.user.UserDTO;
import com.ncjis.dto.user.UserDtos.CreateUserRequest;
import com.ncjis.dto.user.UserDtos.UpdateRolesRequest;
import com.ncjis.dto.user.UserDtos.UpdateUserRequest;
import com.ncjis.entity.Role;
import com.ncjis.entity.User;
import com.ncjis.entity.enums.RoleCode;
import com.ncjis.exception.BusinessRuleException;
import com.ncjis.exception.DuplicateResourceException;
import com.ncjis.exception.ResourceNotFoundException;
import com.ncjis.i18n.MessageKeys;
import com.ncjis.mapper.UserMapper;
import com.ncjis.repository.RoleRepository;
import com.ncjis.repository.UserRepository;
import com.ncjis.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public PageResponse<UserDTO> findAll(String search, Pageable pageable) {
        var page = StringUtils.hasText(search)
                ? userRepository.search(search.trim(), pageable)
                : userRepository.findAll(pageable);
        return PageResponse.of(page, userMapper::toDto);
    }

    @Transactional(readOnly = true)
    public UserDTO findById(UUID id) {
        return userMapper.toDto(requireUser(id));
    }

    @Transactional(readOnly = true)
    public User requireUser(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("User", id));
    }

    @Transactional(readOnly = true)
    public List<UserDTO> findByRole(RoleCode role) {
        return userRepository.findAllByRole(role).stream()
                .map(userMapper::toDto)
                .toList();
    }

    @Transactional
    public UserDTO create(CreateUserRequest request) {
        String email = normaliseEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException(MessageKeys.AUTH_EMAIL_TAKEN, email);
        }

        User user = User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .firstName(request.firstName().trim())
                .lastName(request.lastName().trim())
                .phone(request.phone())
                .badgeNumber(StringUtils.hasText(request.badgeNumber()) ? request.badgeNumber().trim() : null)
                .enabled(true)
                .roles(resolveRoles(request.roles()))
                .build();

        User saved = userRepository.save(user);
        auditLogService.record("USER_CREATED", "User", saved.getId(),
                "Created account " + saved.getEmail() + " with roles " + request.roles());
        return userMapper.toDto(saved);
    }

    @Transactional
    public UserDTO update(UUID id, UpdateUserRequest request) {
        User user = requireUser(id);

        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setPhone(request.phone());
        user.setBadgeNumber(StringUtils.hasText(request.badgeNumber()) ? request.badgeNumber().trim() : null);
        if (request.enabled() != null) {
            user.setEnabled(request.enabled());
        }

        User saved = userRepository.save(user);
        auditLogService.record("USER_UPDATED", "User", saved.getId(), "Updated profile of " + saved.getEmail());
        return userMapper.toDto(saved);
    }

    /**
     * Replaces the caller's role set wholesale.
     *
     * <p>An administrator may not strip their own {@code SUPER_ADMIN} role: doing so
     * is the one mistake that cannot be undone through the API, since it would leave
     * nobody able to grant it back.
     */
    @Transactional
    public UserDTO updateRoles(UUID id, UpdateRolesRequest request, UserPrincipal caller) {
        User user = requireUser(id);

        if (user.getId().equals(caller.getId())
                && caller.isSuperAdmin()
                && !request.roles().contains(RoleCode.SUPER_ADMIN)) {
            throw new BusinessRuleException(MessageKeys.USER_CANNOT_DROP_OWN_ADMIN);
        }

        Set<RoleCode> previous = user.getRoles().stream().map(Role::getCode)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));

        user.setRoles(resolveRoles(request.roles()));
        User saved = userRepository.save(user);

        auditLogService.record("USER_ROLES_CHANGED", "User", saved.getId(),
                "Roles of " + saved.getEmail() + " changed",
                previous.toString(), request.roles().toString());
        return userMapper.toDto(saved);
    }

    /**
     * Deactivates rather than deletes. Users are referenced by reports,
     * investigations and decisions whose integrity must be preserved, and several
     * of those foreign keys are {@code ON DELETE RESTRICT} for exactly that reason.
     */
    @Transactional
    public void deactivate(UUID id, UserPrincipal caller) {
        if (id.equals(caller.getId())) {
            throw new BusinessRuleException(MessageKeys.USER_CANNOT_DEACTIVATE_SELF);
        }

        User user = requireUser(id);
        user.setEnabled(false);
        userRepository.save(user);

        auditLogService.record("USER_DEACTIVATED", "User", id, "Deactivated account " + user.getEmail());
    }

    private Set<Role> resolveRoles(Set<RoleCode> codes) {
        List<Role> roles = roleRepository.findAllByCodeIn(List.copyOf(codes));
        if (roles.size() != codes.size()) {
            throw new BusinessRuleException(MessageKeys.USER_UNKNOWN_ROLES, codes);
        }
        return new LinkedHashSet<>(roles);
    }

    static String normaliseEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
