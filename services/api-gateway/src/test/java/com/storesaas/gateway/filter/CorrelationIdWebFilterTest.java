package com.storesaas.gateway.filter;

import com.storesaas.platform.common.constant.PlatformConstants;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class CorrelationIdWebFilterTest {

    private final CorrelationIdWebFilter filter = new CorrelationIdWebFilter();

    @Test
    void generatesAndForwardsCorrelationIdWhenMissing() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/product/v1/items").build());
        AtomicReference<String> forwardedHeader = new AtomicReference<>();

        WebFilterChain chain = mutatedExchange -> {
            forwardedHeader.set(mutatedExchange.getRequest().getHeaders()
                    .getFirst(PlatformConstants.CORRELATION_ID_HEADER));
            return Mono.empty();
        };

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

        assertThat(forwardedHeader.get()).isNotBlank();
        assertThat(exchange.getResponse().getHeaders().getFirst(PlatformConstants.CORRELATION_ID_HEADER))
                .isEqualTo(forwardedHeader.get());
    }

    @Test
    void preservesIncomingCorrelationId() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/sales/v1/orders")
                        .header(PlatformConstants.CORRELATION_ID_HEADER, "gw-corr-777")
                        .build());
        AtomicReference<String> forwardedHeader = new AtomicReference<>();

        WebFilterChain chain = mutatedExchange -> {
            forwardedHeader.set(mutatedExchange.getRequest().getHeaders()
                    .getFirst(PlatformConstants.CORRELATION_ID_HEADER));
            return Mono.empty();
        };

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

        assertThat(forwardedHeader.get()).isEqualTo("gw-corr-777");
        assertThat(exchange.getResponse().getHeaders().getFirst(PlatformConstants.CORRELATION_ID_HEADER))
                .isEqualTo("gw-corr-777");
    }
}
