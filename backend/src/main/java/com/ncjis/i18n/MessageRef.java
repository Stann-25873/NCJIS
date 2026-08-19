package com.ncjis.i18n;

/**
 * An argument that is itself translatable.
 *
 * <p>Most message arguments are plain data — an email address, a case reference, a
 * count — and are interpolated as they are. A few are words that must also change
 * language, such as the entity name in "Report 42 was not found". Wrapping those in
 * a {@code MessageRef} tells the resolver to translate them before interpolation,
 * instead of pasting an English noun into a French sentence.
 */
public record MessageRef(String key) {

    public static MessageRef of(String key) {
        return new MessageRef(key);
    }
}
