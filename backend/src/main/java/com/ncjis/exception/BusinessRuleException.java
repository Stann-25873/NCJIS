package com.ncjis.exception;

/** Thrown when a request is well-formed but violates a domain rule, e.g. closing an already closed case. Rendered as HTTP 400. */
public class BusinessRuleException extends LocalizedException {

    public BusinessRuleException(String messageKey, Object... args) {
        super(messageKey, args);
    }
}
