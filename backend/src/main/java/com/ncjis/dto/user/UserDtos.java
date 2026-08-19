package com.ncjis.dto.user;

import com.ncjis.dto.auth.AuthDtos;
import com.ncjis.entity.enums.RoleCode;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public final class UserDtos {

    private UserDtos() {
    }

    /** Payload for {@code POST /api/users}: an administrator creating a staff account. */
    public record CreateUserRequest(
            @NotBlank(message = "{validation.email.required}")
            @Email(message = "{validation.email.invalid}")
            @Size(max = 180, message = "{validation.email.tooLong}")
            String email,

            @NotBlank(message = "{validation.password.required}")
            @Pattern(regexp = AuthDtos.PASSWORD_PATTERN, message = "{validation.password.weak}")
            String password,

            @NotBlank(message = "{validation.firstName.required}")
            @Size(max = 80, message = "{validation.name.tooLong}")
            String firstName,

            @NotBlank(message = "{validation.lastName.required}")
            @Size(max = 80, message = "{validation.name.tooLong}")
            String lastName,

            @Size(max = 40, message = "{validation.phone.tooLong}")
            String phone,

            @Size(max = 40, message = "{validation.badgeNumber.tooLong}")
            String badgeNumber,

            @NotEmpty(message = "{validation.roles.required}")
            Set<RoleCode> roles) {
    }

    /**
     * Payload for {@code PUT /api/users/{id}}. Roles are deliberately absent: they
     * are changed through {@code PUT /api/users/{id}/roles} so that a privilege
     * escalation cannot ride along with a phone-number edit.
     */
    public record UpdateUserRequest(
            @NotBlank(message = "{validation.firstName.required}")
            @Size(max = 80, message = "{validation.name.tooLong}")
            String firstName,

            @NotBlank(message = "{validation.lastName.required}")
            @Size(max = 80, message = "{validation.name.tooLong}")
            String lastName,

            @Size(max = 40, message = "{validation.phone.tooLong}")
            String phone,

            @Size(max = 40, message = "{validation.badgeNumber.tooLong}")
            String badgeNumber,

            Boolean enabled) {
    }

    public record UpdateRolesRequest(
            @NotEmpty(message = "{validation.roles.required}")
            Set<RoleCode> roles) {
    }
}
