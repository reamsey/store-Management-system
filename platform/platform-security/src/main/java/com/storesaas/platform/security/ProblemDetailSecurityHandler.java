package com.storesaas.platform.security;

import com.storesaas.platform.exception.CommonErrorCode;
import com.storesaas.platform.exception.ErrorCode;
import com.storesaas.platform.exception.ProblemDetailFactory;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

/**
 * Renders 401/403 Spring Security errors as RFC 9457 {@link ProblemDetail} JSON responses.
 */
public class ProblemDetailSecurityHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    public ProblemDetailSecurityHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException) throws IOException {
        writeProblem(response, CommonErrorCode.UNAUTHORIZED, authException.getMessage());
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException {
        writeProblem(response, CommonErrorCode.FORBIDDEN, accessDeniedException.getMessage());
    }

    private void writeProblem(HttpServletResponse response, ErrorCode errorCode, String detail) throws IOException {
        String message = (detail == null || detail.isBlank()) ? errorCode.defaultMessage() : detail;
        ProblemDetail problem = ProblemDetailFactory.create(errorCode, message);
        response.setStatus(errorCode.status().value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), problem);
    }
}
