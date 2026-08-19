package com.ncjis.exception;

import com.ncjis.i18n.MessageKeys;
import com.ncjis.i18n.Messages;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;

/**
 * Translates every exception that escapes a controller into the {@link ApiError}
 * envelope, so that clients never see a stack trace or a Spring default page.
 *
 * <p>This is also where messages become text: a {@link LocalizedException} carries a
 * key, and it is resolved here, at the one point in the request where the caller's
 * language is known.
 */
@RestControllerAdvice
@RequiredArgsConstructor
@Slf4j
public class GlobalExceptionHandler {

    private final Messages messages;

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex, request);
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiError> handleUnauthorized(UnauthorizedException ex, HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, ex, request);
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiError> handleForbidden(ForbiddenException ex, HttpServletRequest request) {
        return build(HttpStatus.FORBIDDEN, ex, request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return build(HttpStatus.FORBIDDEN, MessageKeys.ERROR_FORBIDDEN, request);
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ApiError> handleDuplicate(DuplicateResourceException ex, HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, ex, request);
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ApiError> handleBusinessRule(BusinessRuleException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex, request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiError> handleAuthentication(AuthenticationException ex, HttpServletRequest request) {
        // Deliberately vague: distinguishing "unknown email" from "wrong password"
        // would let an attacker enumerate accounts.
        return build(HttpStatus.UNAUTHORIZED, MessageKeys.AUTH_INVALID_CREDENTIALS, request);
    }

    /** Bean-validation failures on a {@code @Valid @RequestBody}. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        // Field messages are already localised: the validator resolves the
        // {validation.*} keys against the same bundles through LocaleConfig.
        List<ApiError.FieldViolation> violations = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new ApiError.FieldViolation(error.getField(), error.getDefaultMessage()))
                .toList();

        ApiError body = ApiError.of(
                HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.name(),
                messages.get(MessageKeys.ERROR_VALIDATION),
                request.getRequestURI(),
                violations);
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            IllegalArgumentException.class})
    public ResponseEntity<ApiError> handleBadRequest(Exception ex, HttpServletRequest request) {
        log.debug("Rejected a malformed request on {}: {}", request.getRequestURI(), ex.getMessage());
        return build(HttpStatus.BAD_REQUEST, MessageKeys.ERROR_MALFORMED_REQUEST, request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Database constraint rejected the request on {}", request.getRequestURI(), ex);
        return build(HttpStatus.CONFLICT, MessageKeys.ERROR_CONFLICT, request);
    }

    /**
     * An unmatched path is a 404, not a 500.
     *
     * <p>Both exception types have to be listed. Spring MVC only raises
     * {@code NoHandlerFoundException} when no handler at all applies; because the
     * application serves static resources, an unknown path is instead picked up by
     * the resource handler, which throws {@code NoResourceFoundException} once it
     * finds no file either.
     */
    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ApiError> handleNoHandler(Exception ex, HttpServletRequest request) {
        String message = messages.get(MessageKeys.ERROR_NO_ENDPOINT, request.getMethod(), request.getRequestURI());
        return respond(HttpStatus.NOT_FOUND, message, request);
    }

    /** The path exists but not for this verb, e.g. DELETE on a read-only collection. */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        String message = messages.get(MessageKeys.ERROR_NO_ENDPOINT, request.getMethod(), request.getRequestURI());
        return respond(HttpStatus.METHOD_NOT_ALLOWED, message, request);
    }

    /** Last resort: never leak an internal message to the caller. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, MessageKeys.ERROR_INTERNAL, request);
    }

    private ResponseEntity<ApiError> build(HttpStatus status, LocalizedException ex, HttpServletRequest request) {
        return respond(status, messages.get(ex.getMessageKey(), ex.getArgs()), request);
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String messageKey, HttpServletRequest request) {
        return respond(status, messages.get(messageKey), request);
    }

    private ResponseEntity<ApiError> respond(HttpStatus status, String message, HttpServletRequest request) {
        ApiError body = ApiError.of(status.value(), status.name(), message, request.getRequestURI());
        return ResponseEntity.status(status).body(body);
    }
}
