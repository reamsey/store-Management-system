package com.storesaas.gateway.security;

import com.storesaas.gateway.config.GatewayProperties;
import com.storesaas.platform.common.constant.PlatformConstants;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Reactive Spring Security configuration validating Keycloak JWTs, enforcing CORS,
 * and rendering RFC 9457 {@link ProblemDetail} responses for 401/403 rejections.
 */
@Configuration
@EnableWebFluxSecurity
public class GatewaySecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http,
            GatewayProperties properties,
            CorsConfigurationSource corsConfigurationSource,
            ObjectMapper objectMapper) {
        String[] publicPaths = properties.getSecurity().getPublicPaths().toArray(String[]::new);

        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .authorizeExchange(exchange -> exchange
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .pathMatchers(publicPaths).permitAll()
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakJwtConverter())))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((swe, authEx) ->
                                writeProblemResponse(swe, HttpStatus.UNAUTHORIZED, "COMMON_UNAUTHORIZED",
                                        "Authentication is required", objectMapper))
                        .accessDeniedHandler((swe, deniedEx) ->
                                writeProblemResponse(swe, HttpStatus.FORBIDDEN, "COMMON_FORBIDDEN",
                                        "Access denied", objectMapper)))
                .build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(GatewayProperties properties) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(properties.getCors().getAllowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of(PlatformConstants.CORRELATION_ID_HEADER));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    private Converter<Jwt, Mono<AbstractAuthenticationToken>> keycloakJwtConverter() {
        return jwt -> {
            Collection<GrantedAuthority> authorities = extractRealmAuthorities(jwt);
            return Mono.just(new JwtAuthenticationToken(jwt, authorities, jwt.getSubject()));
        };
    }

    private static Collection<GrantedAuthority> extractRealmAuthorities(Jwt jwt) {
        Object realmAccessObj = jwt.getClaim(PlatformConstants.CLAIM_REALM_ACCESS);
        if (!(realmAccessObj instanceof Map<?, ?> realmAccess)) {
            return List.of();
        }
        Object rolesObj = realmAccess.get(PlatformConstants.CLAIM_ROLES);
        if (!(rolesObj instanceof Collection<?> roles)) {
            return List.of();
        }
        return roles.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .map(String::trim)
                .filter(r -> !r.isBlank())
                .map(r -> {
                    String upper = r.toUpperCase();
                    return upper.startsWith("ROLE_") ? upper : "ROLE_" + upper;
                })
                .<GrantedAuthority>map(SimpleGrantedAuthority::new)
                .toList();
    }

    private static Mono<Void> writeProblemResponse(
            ServerWebExchange exchange,
            HttpStatus status,
            String errorCode,
            String detail,
            ObjectMapper objectMapper) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(status.getReasonPhrase());
        problem.setType(URI.create("urn:storesaas:error:" + errorCode.toLowerCase().replace('_', '-')));
        problem.setProperty("errorCode", errorCode);
        problem.setProperty("timestamp", Instant.now());
        String correlationId = exchange.getRequest().getHeaders().getFirst(PlatformConstants.CORRELATION_ID_HEADER);
        if (correlationId != null && !correlationId.isBlank()) {
            problem.setProperty("correlationId", correlationId);
        }

        byte[] bytes = objectMapper.writeValueAsString(problem).getBytes(StandardCharsets.UTF_8);
        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        return exchange.getResponse().writeWith(
                Mono.just(exchange.getResponse().bufferFactory().wrap(bytes)));
    }
}
