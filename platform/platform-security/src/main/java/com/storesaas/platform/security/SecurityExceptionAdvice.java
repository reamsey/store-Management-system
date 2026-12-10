package com.storesaas.platform.security;

import com.storesaas.platform.exception.CommonErrorCode;
import com.storesaas.platform.exception.ProblemDetailFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Ensures Spring Security method-level exceptions (such as {@code @PreAuthorize} denials)
 * are rendered as RFC 9457 {@link ProblemDetail} 401/403 responses before generic catch-all handlers.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SecurityExceptionAdvice {

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleAccessDenied(AccessDeniedException ex) {
        String detail = (ex.getMessage() == null || ex.getMessage().isBlank())
                ? CommonErrorCode.FORBIDDEN.defaultMessage()
                : ex.getMessage();
        return ResponseEntity.status(CommonErrorCode.FORBIDDEN.status())
                .body(ProblemDetailFactory.create(CommonErrorCode.FORBIDDEN, detail));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> handleAuthentication(AuthenticationException ex) {
        String detail = (ex.getMessage() == null || ex.getMessage().isBlank())
                ? CommonErrorCode.UNAUTHORIZED.defaultMessage()
                : ex.getMessage();
        return ResponseEntity.status(CommonErrorCode.UNAUTHORIZED.status())
                .body(ProblemDetailFactory.create(CommonErrorCode.UNAUTHORIZED, detail));
    }
}
