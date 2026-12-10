package com.storesaas.gateway.security;

import com.storesaas.gateway.config.GatewayProperties;
import com.storesaas.gateway.filter.CorrelationIdWebFilter;
import com.storesaas.platform.common.constant.PlatformConstants;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;

@WebFluxTest(
        controllers = GatewaySecurityTest.TestProbeController.class,
        properties = {
                "spring.cloud.config.enabled=false",
                "spring.cloud.consul.enabled=false",
                "spring.cloud.consul.discovery.enabled=false"
        }
)
@Import({GatewaySecurityConfig.class, CorrelationIdWebFilter.class, GatewaySecurityTest.TestProbeController.class})
@EnableConfigurationProperties(GatewayProperties.class)
class GatewaySecurityTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private ReactiveJwtDecoder reactiveJwtDecoder;

    @Test
    void rejectsUnauthenticatedProtectedRequestWithProblemDetail() {
        webTestClient.get().uri("/api/product/v1/items")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().exists(PlatformConstants.CORRELATION_ID_HEADER)
                .expectBody()
                .jsonPath("$.status").isEqualTo(401)
                .jsonPath("$.errorCode").isEqualTo("COMMON_UNAUTHORIZED");
    }

    @Test
    void permitsHealthAndPublicPaths() {
        webTestClient.get().uri("/actuator/health")
                .exchange()
                .expectStatus().isOk();

        webTestClient.get().uri("/api/product/public/ping")
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void allowsAuthenticatedJwtRequests() {
        webTestClient
                .mutateWith(mockJwt().jwt(jwt -> jwt.subject("user-1").claim("business_id", "biz-1")))
                .get().uri("/api/product/v1/items")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().exists(PlatformConstants.CORRELATION_ID_HEADER);
    }

    @Test
    void enforcesCorsAllowedOrigins() {
        webTestClient.options().uri("http://localhost:8080/api/product/v1/items")
                .header("Origin", "http://localhost:4200")
                .header("Access-Control-Request-Method", "GET")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("Access-Control-Allow-Origin", "http://localhost:4200");

        webTestClient.options().uri("http://localhost:8080/api/product/v1/items")
                .header("Origin", "http://unauthorized.example.com")
                .header("Access-Control-Request-Method", "GET")
                .exchange()
                .expectStatus().isForbidden();
    }

    @RestController
    static class TestProbeController {

        @GetMapping("/api/product/v1/items")
        Mono<String> protectedEndpoint() {
            return Mono.just("ok");
        }

        @GetMapping("/api/product/public/ping")
        Mono<String> publicEndpoint() {
            return Mono.just("pong");
        }

        @GetMapping("/actuator/health")
        Mono<String> healthEndpoint() {
            return Mono.just("{\"status\":\"UP\"}");
        }
    }
}
