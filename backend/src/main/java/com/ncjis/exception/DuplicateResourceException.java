package com.ncjis.exception;

/** Thrown when a uniqueness constraint would be violated, e.g. a duplicate email. Rendered as HTTP 409. */
public class DuplicateResourceException extends LocalizedException {

    public DuplicateResourceException(String messageKey, Object... args) {
        super(messageKey, args);
    }
}
