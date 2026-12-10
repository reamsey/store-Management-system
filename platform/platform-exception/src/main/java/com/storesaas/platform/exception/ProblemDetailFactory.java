package com.storesaas.platform.exception;

import com.storesaas.platform.common.context.CorrelationIdContext;
import org.springframework.http.ProblemDetail;

import java.net.URI;
import java.time.Instant;
import java.util.Map;

/**
 * Shared RFC 9457 {@link ProblemDetail} builder enforcing consistent error metadata across modules.
 */
public final class ProblemDetailFactory {

    private static final String ERROR_TYPE_PREFIX = "urn:storesaas:error:";

    private ProblemDetailFactory() {
    }

    public static ProblemDetail create(ErrorCode errorCode, String detail) {
        return create(errorCode, detail, Map.of());
    }

    public static ProblemDetail create(ErrorCode errorCode, String detail, Map<String, Object> properties) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(errorCode.status(), detail);
        problem.setTitle(errorCode.status().getReasonPhrase());
        problem.setType(URI.create(ERROR_TYPE_PREFIX + errorCode.code().toLowerCase().replace('_', '-')));
        problem.setProperty("errorCode", errorCode.code());
        problem.setProperty("timestamp", Instant.now());
        CorrelationIdContext.getCorrelationId()
                .ifPresent(correlationId -> problem.setProperty("correlationId", correlationId));
        if (properties != null) {
            properties.forEach(problem::setProperty);
        }
        return problem;
    }
}
