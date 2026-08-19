package com.ncjis.exception;

/** Thrown when an authenticated user lacks the right to touch a resource. Rendered as HTTP 403. */
public class ForbiddenException extends LocalizedException {

    public ForbiddenException(String messageKey, Object... args) {
        super(messageKey, args);
    }
}
