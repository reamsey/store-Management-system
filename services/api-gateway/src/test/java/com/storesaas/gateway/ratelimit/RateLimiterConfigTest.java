package com.storesaas.gateway.ratelimit;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import reactor.test.StepVerifier;

import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimiterConfigTest {

    private final KeyResolver keyResolver = new RateLimiterConfig().userOrIpKeyResolver();

    @Test
    void resolvesBusinessAndSubjectWhenAuthenticated() {
        Jwt jwt = Jwt.withTokenValue("tok")
                .header("alg", "RS256")
                .subject("user-10")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .claim("business_id", "biz-55")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/sales/v1/orders").build());
        JwtAuthenticationToken auth = new JwtAuthenticationToken(
                jwt, List.of(new SimpleGrantedAuthority("ROLE_USER")));

        StepVerifier.create(keyResolver.resolve(exchange)
                        .contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth)))
                .expectNext("biz-55:user-10")
                .verifyComplete();
    }

    @Test
    void resolvesClientIpWhenUnauthenticated() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/product/public/ping")
                        .remoteAddress(new InetSocketAddress("10.0.0.12", 54321))
                        .build());

        StepVerifier.create(keyResolver.resolve(exchange))
                .expectNext("10.0.0.12")
                .verifyComplete();

        assertThat(RateLimiterConfig.resolveClientIp(null, "203.0.113.5, 10.0.0.1")).isEqualTo("203.0.113.5");
        assertThat(RateLimiterConfig.resolveClientIp(null, null)).isEqualTo("anonymous");
    }
}
