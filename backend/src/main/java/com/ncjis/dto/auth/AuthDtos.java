package com.ncjis.dto.auth;

import com.ncjis.dto.user.UserDTO;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Payloads of the {@code /api/auth} endpoints, grouped in one file because they
 * only make sense together.
 *
 * <p>Every {@code message} is a bundle key rather than a sentence, so the field
 * errors a client receives are in the language it asked for.
 */
public final class AuthDtos {

    /**
     * At least eight characters with one lower-case letter, one upper-case letter,
     * one digit and one symbol. The upper bound of 72 is BCrypt's own limit: bytes
     * beyond it are silently ignored by the algorithm, so accepting a longer
     * password would promise strength the hash does not deliver.
     */
    public static final String PASSWORD_PATTERN =
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,72}$";

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "{validation.email.required}")
            @Email(message = "{validation.email.invalid}")
            @Size(max = 180, message = "{validation.email.tooLong}")
            String email,

            @NotBlank(message = "{validation.password.required}")
            @Pattern(regexp = PASSWORD_PATTERN, message = "{validation.password.weak}")
            String password,

            @NotBlank(message = "{validation.firstName.required}")
            @Size(max = 80, message = "{validation.name.tooLong}")
            String firstName,

            @NotBlank(message = "{validation.lastName.required}")
            @Size(max = 80, message = "{validation.name.tooLong}")
            String lastName,

            @Size(max = 40, message = "{validation.phone.tooLong}")
            String phone) {
    }

    public record LoginRequest(
            @NotBlank(message = "{validation.email.required}")
            @Email(message = "{validation.email.invalid}")
            String email,

            @NotBlank(message = "{validation.password.required}")
            String password) {
    }

    /**
     * @param expiresIn token lifetime in seconds, so the client can refresh ahead of expiry
     */
    public record AuthResponse(
            String token,
            String tokenType,
            long expiresIn,
            UserDTO user) {

        public static AuthResponse bearer(String token, long expiresInSeconds, UserDTO user) {
            return new AuthResponse(token, "Bearer", expiresInSeconds, user);
        }
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "{validation.password.current.required}")
            String currentPassword,

            @NotBlank(message = "{validation.password.required}")
            @Pattern(regexp = PASSWORD_PATTERN, message = "{validation.password.weak}")
            String newPassword) {
    }

    public record MessageResponse(String message) {
    }
}
