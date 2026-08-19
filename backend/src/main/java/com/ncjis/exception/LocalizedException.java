package com.ncjis.exception;

/**
 * Base class for every exception whose message reaches a user.
 *
 * <p>The platform answers in French or in English depending on the request, so an
 * exception carries a message <em>key</em> and its arguments rather than a finished
 * sentence. {@code GlobalExceptionHandler} resolves the pair against the message
 * bundles at the moment it writes the response, when the caller's locale is known.
 *
 * <p>{@code getMessage()} deliberately returns the key. It is what appears in logs
 * and in test failures, where a stable identifier is more useful than a sentence in
 * whichever language happened to be active.
 */
public abstract class LocalizedException extends RuntimeException {

    private final transient Object[] args;

    protected LocalizedException(String messageKey, Object... args) {
        super(messageKey);
        this.args = args == null ? new Object[0] : args.clone();
    }

    public String getMessageKey() {
        return super.getMessage();
    }

    public Object[] getArgs() {
        return args.clone();
    }
}
