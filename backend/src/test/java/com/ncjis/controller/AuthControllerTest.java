package com.ncjis.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ncjis.entity.User;
import com.ncjis.entity.enums.RoleCode;
import com.ncjis.security.JwtProperties;
import com.ncjis.support.AbstractIntegrationTest;
import com.ncjis.support.TestFixtures;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class AuthControllerTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TestFixtures fixtures;

    @Autowired
    private JwtProperties jwtProperties;

    @Test
    @DisplayName("register creates a CITIZEN account and returns a usable token")
    void registerCreatesCitizen() throws Exception {
        String email = "newcitizen-" + UUID.randomUUID() + "@test.ncjis";

        String body = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", "Str0ng!Pass",
                                "firstName", "Ada",
                                "lastName", "Lovelace"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.email").value(email))
                .andExpect(jsonPath("$.user.roles[0]").value("CITIZEN"))
                // The password hash must never reach the client.
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();

        String token = objectMapper.readTree(body).get("token").asText();

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    @DisplayName("register refuses an email that is already taken")
    void registerRejectsDuplicateEmail() throws Exception {
        User existing = fixtures.user(RoleCode.CITIZEN);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", existing.getEmail(),
                                "password", "Str0ng!Pass",
                                "firstName", "Ada",
                                "lastName", "Lovelace"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CONFLICT"));
    }

    @Test
    @DisplayName("register refuses a password that fails the complexity rule")
    void registerRejectsWeakPassword() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "weak-" + UUID.randomUUID() + "@test.ncjis",
                                "password", "password",
                                "firstName", "Ada",
                                "lastName", "Lovelace"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("password"));
    }

    @Test
    @DisplayName("login returns a token for valid credentials")
    void loginSucceeds() throws Exception {
        User user = fixtures.user(RoleCode.POLICE_OFFICER);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", user.getEmail(),
                                "password", TestFixtures.DEFAULT_PASSWORD))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.roles[0]").value("POLICE_OFFICER"));
    }

    @Test
    @DisplayName("login with a wrong password is rejected without revealing which half was wrong")
    void loginWithWrongCredentialsFails() throws Exception {
        User user = fixtures.user(RoleCode.CITIZEN);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", user.getEmail(),
                                "password", "Wr0ng!Password"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    @DisplayName("a protected endpoint refuses a request with no token")
    void protectedEndpointRequiresToken() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/auth/me"));
    }

    @Test
    @DisplayName("a protected endpoint refuses an expired token")
    void protectedEndpointRefusesExpiredToken() throws Exception {
        User user = fixtures.user(RoleCode.CITIZEN);
        String expired = expiredTokenFor(user);

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + expired))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("a protected endpoint refuses a token signed with the wrong key")
    void protectedEndpointRefusesForgedToken() throws Exception {
        String forged = Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .claim("email", "attacker@test.ncjis")
                .claim("roles", java.util.List.of("ROLE_SUPER_ADMIN"))
                .issuer(jwtProperties.issuer())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(
                        "a_completely_different_key_that_is_long_enough_12345".getBytes(StandardCharsets.UTF_8)))
                .compact();

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + forged))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("change-password accepts the new password and rejects the old one afterwards")
    void changePassword() throws Exception {
        User user = fixtures.user(RoleCode.CITIZEN);
        String token = tokenFor(user.getEmail(), TestFixtures.DEFAULT_PASSWORD);
        String newPassword = "Rotated!2026";

        mockMvc.perform(put("/api/auth/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", TestFixtures.DEFAULT_PASSWORD,
                                "newPassword", newPassword))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", user.getEmail(),
                                "password", TestFixtures.DEFAULT_PASSWORD))))
                .andExpect(status().isUnauthorized());

        assertThat(tokenFor(user.getEmail(), newPassword)).isNotBlank();
    }

    @Test
    @DisplayName("change-password refuses a wrong current password")
    void changePasswordRejectsWrongCurrent() throws Exception {
        User user = fixtures.user(RoleCode.CITIZEN);
        String token = tokenFor(user.getEmail(), TestFixtures.DEFAULT_PASSWORD);

        mockMvc.perform(put("/api/auth/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", "Not!TheCurrent1",
                                "newPassword", "Rotated!2026"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("logout revokes the token it was called with")
    void logoutRevokesToken() throws Exception {
        User user = fixtures.user(RoleCode.CITIZEN);
        String token = tokenFor(user.getEmail(), TestFixtures.DEFAULT_PASSWORD);

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    private String tokenFor(String email, String password) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", password))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("token").asText();
    }

    /** Signs a token with the real key but an expiry already in the past. */
    private String expiredTokenFor(User user) {
        return Jwts.builder()
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .claim("roles", java.util.List.of("ROLE_CITIZEN"))
                .issuer(jwtProperties.issuer())
                .issuedAt(new Date(System.currentTimeMillis() - 7_200_000))
                .expiration(new Date(System.currentTimeMillis() - 3_600_000))
                .signWith(Keys.hmacShaKeyFor(jwtProperties.secret().getBytes(StandardCharsets.UTF_8)))
                .compact();
    }
}
