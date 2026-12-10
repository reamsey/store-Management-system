package com.storesaas.platform.client;

import com.storesaas.platform.common.constant.PlatformConstants;
import com.storesaas.platform.common.context.CorrelationIdContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;

/**
 * Outbound {@link ClientHttpRequestInterceptor} propagating {@code Authorization} (JWT) and {@code X-Correlation-Id}.
 */
public class AuthAndCorrelationInterceptor implements ClientHttpRequestInterceptor {

    private final BearerTokenProvider bearerTokenProvider;

    public AuthAndCorrelationInterceptor(BearerTokenProvider bearerTokenProvider) {
        this.bearerTokenProvider = bearerTokenProvider;
    }

    @Override
    public ClientHttpResponse intercept(
            HttpRequest request,
            byte[] body,
            ClientHttpRequestExecution execution) throws IOException {
        HttpHeaders headers = request.getHeaders();
        if (!headers.containsHeader(PlatformConstants.CORRELATION_ID_HEADER)) {
            headers.set(PlatformConstants.CORRELATION_ID_HEADER, CorrelationIdContext.getOrGenerateCorrelationId());
        }
        if (!headers.containsHeader(PlatformConstants.AUTHORIZATION_HEADER)) {
            bearerTokenProvider.getBearerToken()
                    .filter(token -> !token.isBlank())
                    .ifPresent(token -> headers.setBearerAuth(token));
        }
        return execution.execute(request, body);
    }
}
