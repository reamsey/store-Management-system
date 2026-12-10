package com.storesaas.platform.client;

import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.util.Objects;

/**
 * Factory creating declarative {@code @HttpExchange} service proxies backed by a load-balanced {@link RestClient}.
 */
public class PlatformClientFactory {

    private final RestClient.Builder restClientBuilder;
    private final AuthAndCorrelationInterceptor interceptor;
    private final PlatformClientErrorHandler errorHandler;

    public PlatformClientFactory(
            RestClient.Builder restClientBuilder,
            AuthAndCorrelationInterceptor interceptor,
            PlatformClientErrorHandler errorHandler) {
        this.restClientBuilder = Objects.requireNonNull(restClientBuilder, "restClientBuilder must not be null");
        this.interceptor = Objects.requireNonNull(interceptor, "interceptor must not be null");
        this.errorHandler = Objects.requireNonNull(errorHandler, "errorHandler must not be null");
    }

    public <T> T createClient(String serviceName, Class<T> clientInterface) {
        if (serviceName == null || serviceName.isBlank()) {
            throw new IllegalArgumentException("serviceName must not be blank");
        }
        String baseUrl = serviceName.startsWith("http://") || serviceName.startsWith("https://")
                ? serviceName
                : "http://" + serviceName.trim();

        RestClient restClient = restClientBuilder.clone()
                .baseUrl(baseUrl)
                .requestInterceptor(interceptor)
                .defaultStatusHandler(HttpStatusCode::isError, errorHandler)
                .build();

        HttpServiceProxyFactory factory = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(restClient))
                .build();
        return factory.createClient(clientInterface);
    }
}
