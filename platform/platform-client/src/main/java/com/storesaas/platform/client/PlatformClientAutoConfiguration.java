package com.storesaas.platform.client;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;

/**
 * Auto-configuration for Consul-resolved declarative HTTP clients with JWT and correlation ID propagation.
 */
@AutoConfiguration
public class PlatformClientAutoConfiguration {

    @Bean
    @LoadBalanced
    @ConditionalOnMissingBean(name = "loadBalancedRestClientBuilder")
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    @ConditionalOnMissingBean
    public BearerTokenProvider defaultBearerTokenProvider() {
        return SecurityContextBearerTokenLookup.create();
    }

    @Bean
    @ConditionalOnMissingBean
    public AuthAndCorrelationInterceptor authAndCorrelationInterceptor(BearerTokenProvider bearerTokenProvider) {
        return new AuthAndCorrelationInterceptor(bearerTokenProvider);
    }

    @Bean
    @ConditionalOnMissingBean
    public PlatformClientErrorHandler platformClientErrorHandler(ObjectMapper objectMapper) {
        return new PlatformClientErrorHandler(objectMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    public PlatformClientFactory platformClientFactory(
            RestClient.Builder loadBalancedRestClientBuilder,
            AuthAndCorrelationInterceptor interceptor,
            PlatformClientErrorHandler errorHandler) {
        return new PlatformClientFactory(loadBalancedRestClientBuilder, interceptor, errorHandler);
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(Jwt.class)
    static class SecurityContextBearerTokenLookup {
        static BearerTokenProvider create() {
            return () -> {
                try {
                    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                    if (auth instanceof JwtAuthenticationToken jwtAuth) {
                        return Optional.ofNullable(jwtAuth.getToken().getTokenValue());
                    }
                    if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
                        return Optional.ofNullable(jwt.getTokenValue());
                    }
                } catch (NoClassDefFoundError ignored) {
                    // Spring Security is optional
                }
                return Optional.empty();
            };
        }
    }
}
