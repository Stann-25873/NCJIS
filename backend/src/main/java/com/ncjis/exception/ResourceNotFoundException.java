package com.ncjis.exception;

import com.ncjis.i18n.MessageKeys;
import com.ncjis.i18n.MessageRef;

/** Thrown when an addressed resource does not exist. Rendered as HTTP 404. */
public class ResourceNotFoundException extends LocalizedException {

    public ResourceNotFoundException(String messageKey, Object... args) {
        super(messageKey, args);
    }

    /**
     * Convenience for the common "Report abc-123 was not found" shape. The entity
     * name is itself a key, so the translated message names the entity in the
     * caller's language rather than in Java's.
     */
    public static ResourceNotFoundException of(String entity, Object id) {
        return new ResourceNotFoundException(
                MessageKeys.ERROR_NOT_FOUND, MessageRef.of("entity." + entity), id);
    }
}
