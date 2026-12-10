package com.storesaas.platform.client;

import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.exception.CommonErrorCode;
import org.springframework.http.HttpRequest;
import org.springframework.http.ProblemDetail;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Translates downstream HTTP 4xx/5xx responses (including RFC 9457 {@link ProblemDetail}) into {@link BusinessException}.
 */
public class PlatformClientErrorHandler implements RestClient.ResponseSpec.ErrorHandler {

    private final ObjectMapper objectMapper;

    public PlatformClientErrorHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void handle(HttpRequest request, ClientHttpResponse response) throws IOException {
        byte[] bytes = response.getBody().readAllBytes();
        int statusCode = response.getStatusCode().value();
        String detail = "Downstream call to %s %s failed with status %d"
                .formatted(request.getMethod(), request.getURI(), statusCode);

        if (bytes.length > 0) {
            try {
                ProblemDetail problem = objectMapper.readValue(bytes, ProblemDetail.class);
                if (problem != null && problem.getDetail() != null && !problem.getDetail().isBlank()) {
                    detail = problem.getDetail();
                }
                Object downstreamCode = problem != null && problem.getProperties() != null
                        ? problem.getProperties().get("errorCode")
                        : null;
                throw new BusinessException(
                        CommonErrorCode.DOWNSTREAM_SERVICE_ERROR,
                        detail,
                        Map.of(
                                "downstreamStatus", statusCode,
                                "downstreamErrorCode", downstreamCode != null ? downstreamCode : "UNKNOWN"));
            } catch (BusinessException ex) {
                throw ex;
            } catch (RuntimeException ignored) {
                String rawBody = new String(bytes, StandardCharsets.UTF_8);
                if (!rawBody.isBlank()) {
                    detail = rawBody;
                }
            }
        }

        throw new BusinessException(
                CommonErrorCode.DOWNSTREAM_SERVICE_ERROR,
                detail,
                Map.of("downstreamStatus", statusCode));
    }
}
