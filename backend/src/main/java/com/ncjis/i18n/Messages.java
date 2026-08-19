package com.ncjis.i18n;

import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Resolves message keys into the caller's language.
 *
 * <p>Services and exception handlers use this instead of writing sentences inline,
 * which is what keeps the API bilingual: the same code path answers in English or
 * in French depending on the request's {@code Accept-Language} header.
 *
 * <p>The active locale comes from {@link LocaleContextHolder}, which Spring MVC
 * populates per request from the {@code LocaleResolver}. Outside a request — a
 * scheduled job, a startup task — it falls back to English.
 */
@Component
@RequiredArgsConstructor
public class Messages {

    private final MessageSource messageSource;

    /** Resolves {@code key} in the language of the current request. */
    public String get(String key, Object... args) {
        return get(currentLocale(), key, args);
    }

    /** Resolves {@code key} in an explicit language, ignoring the current request. */
    public String get(Locale locale, String key, Object... args) {
        return messageSource.getMessage(key, resolveArgs(locale, args), locale);
    }

    /**
     * Translates any argument that is itself a message reference, so that a noun
     * embedded in a sentence changes language along with the sentence.
     */
    private Object[] resolveArgs(Locale locale, Object[] args) {
        if (args == null || args.length == 0) {
            return args;
        }
        Object[] resolved = new Object[args.length];
        for (int i = 0; i < args.length; i++) {
            resolved[i] = args[i] instanceof MessageRef ref
                    ? messageSource.getMessage(ref.key(), null, ref.key(), locale)
                    : args[i];
        }
        return resolved;
    }

    /**
     * Resolves a key that may not exist, returning {@code fallback} instead of the
     * key itself. Used for optional text such as an enum label.
     */
    public String getOrDefault(String key, String fallback, Object... args) {
        return messageSource.getMessage(key, args, fallback, currentLocale());
    }

    private Locale currentLocale() {
        Locale locale = LocaleContextHolder.getLocale();
        return locale == null ? Locale.ENGLISH : locale;
    }
}
