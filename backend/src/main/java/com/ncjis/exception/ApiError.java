package com.ncjis.exception;

import java.time.Instant;
import java.util.List;

/**
 * The single error envelope returned by every failing endpoint.
 *
 * <pre>
 * {
 *   "timestamp": "2026-01-15T10:30:00Z",
 *   "status": 403,
 *   "error": "FORBIDDEN",
 *   "message": "...",
 *   "path": "/api/..."
 * }
 * </pre>
 *
 * {@code details} is only present for validation failures, where the client needs
 * to know which fields were rejected.
 */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldViolation> details) {

    public static ApiError of(int status, String error, String message, String path) {
        return new ApiError(Instant.now(), status, error, message, path, null);
    }

    public static ApiError of(int status, String error, String message, String path, List<FieldViolation> details) {
        return new ApiError(Instant.now(), status, error, message, path, details);
    }

    public record FieldViolation(String field, String message) {
    }
}
