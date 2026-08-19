package com.ncjis.config;

import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.List;
import java.util.Locale;

/**
 * French and English support for everything the API says to a user.
 *
 * <p>The platform is bilingual, so no user-facing string is hard-coded in Java.
 * Error messages, validation failures and notification texts are all keys resolved
 * against {@code messages.properties} (English) and {@code messages_fr.properties}
 * (French).
 *
 * <p>The API is stateless, so the language cannot come from a session: it is
 * negotiated per request from the {@code Accept-Language} header, which is exactly
 * what a browser and the phase-2 SPA already send. English is the fallback when the
 * header is absent or asks for a language we do not have.
 */
@Configuration
public class LocaleConfig {

    public static final Locale ENGLISH = Locale.ENGLISH;
    public static final Locale FRENCH = Locale.FRENCH;

    /** The languages the platform ships; the first entry is the default. */
    public static final List<Locale> SUPPORTED_LOCALES = List.of(ENGLISH, FRENCH);

    @Bean
    public LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver resolver = new AcceptHeaderLocaleResolver();
        resolver.setDefaultLocale(ENGLISH);
        resolver.setSupportedLocales(SUPPORTED_LOCALES);
        return resolver;
    }

    @Bean
    public MessageSource messageSource() {
        ReloadableResourceBundleMessageSource messageSource = new ReloadableResourceBundleMessageSource();
        messageSource.setBasenames("classpath:i18n/messages", "classpath:i18n/validation");
        messageSource.setDefaultEncoding("UTF-8");
        // Fall back to the English bundle rather than to the JVM's platform locale,
        // which would otherwise leak the server's language into a client's response.
        messageSource.setFallbackToSystemLocale(false);
        messageSource.setDefaultLocale(ENGLISH);
        // A missing key surfaces as the key itself, which is far easier to spot in a
        // response than a silently empty string.
        messageSource.setUseCodeAsDefaultMessage(true);
        return messageSource;
    }

    /**
     * Routes bean-validation messages through the same bundles, so that
     * {@code @NotBlank(message = "{validation.title.required}")} is translated too.
     */
    @Bean
    public LocalValidatorFactoryBean getValidator(MessageSource messageSource) {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setValidationMessageSource(messageSource);
        return validator;
    }
}
