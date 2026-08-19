package com.ncjis.exception;

/** Thrown when credentials are missing, invalid or revoked. Rendered as HTTP 401. */
public class UnauthorizedException extends LocalizedException {

    public UnauthorizedException(String messageKey, Object... args) {
        super(messageKey, args);
    }
}
