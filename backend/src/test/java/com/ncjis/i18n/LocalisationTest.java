package com.ncjis.i18n;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ncjis.entity.User;
import com.ncjis.entity.enums.RoleCode;
import com.ncjis.security.JwtProvider;
import com.ncjis.support.AbstractIntegrationTest;
import com.ncjis.support.TestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Guards the French/English contract.
 *
 * <p>The platform is bilingual, so "it works" means the same request answers in the
 * language it asked for — and that neither bundle is quietly missing a key.
 */
@AutoConfigureMockMvc
class LocalisationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private Messages messages;

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    private TestFixtures fixtures;

    @Test
    @DisplayName("the English and French bundles define exactly the same keys")
    void bundlesAreInSync() throws Exception {
        assertSameKeys("i18n/messages.properties", "i18n/messages_fr.properties");
        assertSameKeys("i18n/validation.properties", "i18n/validation_fr.properties");
    }

    @Test
    @DisplayName("every key declared in MessageKeys resolves in both languages")
    void everyDeclaredKeyResolves() throws Exception {
        Properties english = load("i18n/messages.properties");

        for (var field : MessageKeys.class.getDeclaredFields()) {
            if (!field.getType().equals(String.class)) {
                continue;
            }
            String key = (String) field.get(null);
            assertThat(english.getProperty(key))
                    .as("key %s declared in MessageKeys but absent from messages.properties", key)
                    .isNotNull();
        }
    }

    @Test
    @DisplayName("an unauthenticated error is returned in the requested language")
    void errorsFollowAcceptLanguage() throws Exception {
        mockMvc.perform(get("/api/auth/me").header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication is required to access this resource"));

        mockMvc.perform(get("/api/auth/me").header(HttpHeaders.ACCEPT_LANGUAGE, "fr"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                        .value("Une authentification est requise pour accéder à cette ressource"));
    }

    @Test
    @DisplayName("an unsupported language falls back to English rather than to the server's locale")
    void unknownLanguageFallsBackToEnglish() throws Exception {
        mockMvc.perform(get("/api/auth/me").header(HttpHeaders.ACCEPT_LANGUAGE, "de"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication is required to access this resource"));

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication is required to access this resource"));
    }

    @Test
    @DisplayName("validation messages are translated field by field")
    void validationMessagesAreTranslated() throws Exception {
        String payload = objectMapper.writeValueAsString(Map.of(
                "email", "not-an-email",
                "password", "weak",
                "firstName", "",
                "lastName", "Doe"));

        mockMvc.perform(post("/api/auth/register")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "fr")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La validation de la requête a échoué"))
                .andExpect(jsonPath("$.details[?(@.field=='email')].message")
                        .value(org.hamcrest.Matchers.hasItem("Cette adresse e-mail n’est pas valide")));

        mockMvc.perform(post("/api/auth/register")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[?(@.field=='email')].message")
                        .value(org.hamcrest.Matchers.hasItem("This is not a valid email address")));
    }

    @Test
    @DisplayName("the entity name inside a 404 is translated too, not pasted in English")
    void notFoundTranslatesTheEntityName() throws Exception {
        User admin = fixtures.user(RoleCode.SUPER_ADMIN);
        String bearer = "Bearer " + jwtProvider.generateToken(fixtures.principal(admin));
        UUID missing = UUID.randomUUID();

        mockMvc.perform(get("/api/reports/" + missing)
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Report " + missing + " was not found"));

        mockMvc.perform(get("/api/reports/" + missing)
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "fr"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Signalement " + missing + " est introuvable"));
    }

    @Test
    @DisplayName("a notification is rendered in the reader's language, not the writer's")
    void notificationsAreRenderedPerReader() {
        String english = messages.get(Locale.ENGLISH, MessageKeys.REPORT_NOTIFY_STATUS_CHANGED,
                "RPT-2026-000001", "UNDER_REVIEW");
        String french = messages.get(Locale.FRENCH, MessageKeys.REPORT_NOTIFY_STATUS_CHANGED,
                "RPT-2026-000001", "UNDER_REVIEW");

        assertThat(english).isEqualTo("Your report RPT-2026-000001 is now UNDER_REVIEW");
        assertThat(french).isEqualTo("Votre signalement RPT-2026-000001 est désormais au statut UNDER_REVIEW");
    }

    /**
     * French text is full of apostrophes, and MessageFormat treats the straight
     * quote as an escape character as soon as a message takes arguments. The bundle
     * uses the typographic apostrophe throughout to avoid that; this check keeps it
     * that way.
     */
    @Test
    @DisplayName("the French bundle avoids straight apostrophes, which MessageFormat would eat")
    void frenchBundleUsesTypographicApostrophes() throws Exception {
        for (String bundle : new String[]{"i18n/messages_fr.properties", "i18n/validation_fr.properties"}) {
            Properties properties = load(bundle);
            for (String key : properties.stringPropertyNames()) {
                assertThat(properties.getProperty(key))
                        .as("%s in %s uses a straight apostrophe", key, bundle)
                        .doesNotContain("'");
            }
        }
    }

    private void assertSameKeys(String englishBundle, String frenchBundle) throws Exception {
        Set<String> english = new TreeSet<>(load(englishBundle).stringPropertyNames());
        Set<String> french = new TreeSet<>(load(frenchBundle).stringPropertyNames());

        assertThat(french).as("keys missing from %s", frenchBundle).containsAll(english);
        assertThat(english).as("keys missing from %s", englishBundle).containsAll(french);
    }

    private Properties load(String path) throws Exception {
        Properties properties = new Properties();
        try (InputStream stream = new ClassPathResource(path).getInputStream()) {
            properties.load(new java.io.InputStreamReader(stream, StandardCharsets.UTF_8));
        }
        return properties;
    }
}
