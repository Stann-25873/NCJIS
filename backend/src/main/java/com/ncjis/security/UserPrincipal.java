package com.ncjis.security;

import com.ncjis.entity.Role;
import com.ncjis.entity.User;
import com.ncjis.entity.enums.RoleCode;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * The authenticated caller as Spring Security sees them.
 *
 * <p>Kept detached from the JPA {@link User} entity: it carries only what
 * authorization decisions need, so no lazy proxy ever leaks into the security
 * context or into a token.
 */
public class UserPrincipal implements UserDetails {

    private final UUID id;
    private final String email;
    private final String passwordHash;
    private final boolean enabled;
    private final Set<RoleCode> roles;
    private final List<GrantedAuthority> authorities;

    private UserPrincipal(UUID id, String email, String passwordHash, boolean enabled, Set<RoleCode> roles) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.enabled = enabled;
        this.roles = roles;
        this.authorities = roles.stream()
                .map(role -> (GrantedAuthority) new SimpleGrantedAuthority(role.authority()))
                .toList();
    }

    public static UserPrincipal from(User user) {
        Set<RoleCode> codes = user.getRoles().stream()
                .map(Role::getCode)
                .collect(Collectors.toUnmodifiableSet());
        return new UserPrincipal(user.getId(), user.getEmail(), user.getPasswordHash(), user.isEnabled(), codes);
    }

    /**
     * Rebuilds a principal from a verified token, so that an authenticated request
     * costs no database round-trip.
     */
    public static UserPrincipal fromToken(UUID id, String email, Collection<String> authorities) {
        Set<RoleCode> codes = authorities.stream()
                .map(authority -> authority.startsWith("ROLE_") ? authority.substring(5) : authority)
                .map(RoleCode::valueOf)
                .collect(Collectors.toUnmodifiableSet());
        return new UserPrincipal(id, email, null, true, codes);
    }

    public UUID getId() {
        return id;
    }

    public Set<RoleCode> getRoles() {
        return roles;
    }

    public boolean hasRole(RoleCode role) {
        return roles.contains(role);
    }

    public boolean hasAnyRole(RoleCode... candidates) {
        for (RoleCode candidate : candidates) {
            if (roles.contains(candidate)) {
                return true;
            }
        }
        return false;
    }

    public boolean isSuperAdmin() {
        return roles.contains(RoleCode.SUPER_ADMIN);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
