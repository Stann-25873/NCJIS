package com.ncjis.security;

import com.ncjis.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.UUID;

/**
 * Small read-only view over the security context, so that services do not have to
 * touch {@link SecurityContextHolder} directly.
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static Optional<UserPrincipal> find() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }
        return authentication.getPrincipal() instanceof UserPrincipal principal
                ? Optional.of(principal)
                : Optional.empty();
    }

    /** @throws UnauthorizedException when the call is not authenticated */
    public static UserPrincipal require() {
        return find().orElseThrow(() -> new UnauthorizedException("No authenticated user in the security context"));
    }

    public static Optional<UUID> findId() {
        return find().map(UserPrincipal::getId);
    }
}
