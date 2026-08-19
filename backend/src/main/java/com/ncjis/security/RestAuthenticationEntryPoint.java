package com.ncjis.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ncjis.exception.ApiError;
import com.ncjis.i18n.MessageKeys;
import com.ncjis.i18n.Messages;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Renders authentication and authorization failures raised inside the filter chain
 * using the same {@link ApiError} envelope — and the same message bundles — as
 * {@code GlobalExceptionHandler}. Without this, Spring Security would answer with an
 * empty body or an HTML page, in English only, and clients would have two different
 * error formats to parse.
 */
@Component
@RequiredArgsConstructor
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;
    private final Messages messages;

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException) throws IOException {
        write(request, response, HttpStatus.UNAUTHORIZED, MessageKeys.ERROR_UNAUTHENTICATED);
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException {
        write(request, response, HttpStatus.FORBIDDEN, MessageKeys.ERROR_FORBIDDEN);
    }

    private void write(HttpServletRequest request, HttpServletResponse response, HttpStatus status, String messageKey)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        ApiError body = ApiError.of(
                status.value(), status.name(), messages.get(messageKey), request.getRequestURI());
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
