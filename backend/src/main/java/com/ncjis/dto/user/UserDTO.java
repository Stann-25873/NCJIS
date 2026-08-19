package com.ncjis.dto.user;

import com.ncjis.entity.enums.RoleCode;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/** Read model for a user. Never carries {@code passwordHash}. */
public record UserDTO(
        UUID id,
        String email,
        String firstName,
        String lastName,
        String fullName,
        String phone,
        String badgeNumber,
        boolean enabled,
        Set<RoleCode> roles,
        Instant createdAt,
        Instant updatedAt) {
}
