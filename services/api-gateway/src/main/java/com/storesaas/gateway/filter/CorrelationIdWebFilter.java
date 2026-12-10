package com.storesaas.gateway.filter;

import com.storesaas.platform.common.constant.PlatformConstants;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Reactive filter ensuring every request and response carries an {@code X-Correlation-Id} header
 * and forwards it downstream through the gateway.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdWebFilter implements WebFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String incoming = exchange.getRequest().getHeaders().getFirst(PlatformConstants.CORRELATION_ID_HEADER);
        String correlationId = (incoming == null || incoming.isBlank())
                ? UUID.randomUUID().toString()
                : incoming.trim();

        ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                .header(PlatformConstants.CORRELATION_ID_HEADER, correlationId)
                .build();

        exchange.getResponse().getHeaders().set(PlatformConstants.CORRELATION_ID_HEADER, correlationId);
        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }
}
