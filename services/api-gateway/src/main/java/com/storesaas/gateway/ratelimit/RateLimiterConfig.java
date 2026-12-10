package com.storesaas.gateway.ratelimit;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;

/**
 * Configures Redis-backed rate limiting key resolution using the authenticated JWT subject
 * (or client IP address for unauthenticated requests).
 */
@Configuration
public class RateLimiterConfig {

    @Bean
    public KeyResolver userOrIpKeyResolver() {
        return exchange -> ReactiveSecurityContextHolder.getContext()
                .map(SecurityContext::getAuthentication)
                .filter(auth -> auth != null && auth.isAuthenticated())
                .map(auth -> {
                    if (auth instanceof JwtAuthenticationToken jwtAuth) {
                        Object businessId = jwtAuth.getToken().getClaim("business_id");
                        String subject = jwtAuth.getToken().getSubject();
                        return (businessId != null ? businessId + ":" : "") + subject;
                    }
                    return auth.getName();
                })
                .switchIfEmpty(Mono.fromSupplier(() -> resolveClientIp(exchange.getRequest().getRemoteAddress(),
                        exchange.getRequest().getHeaders().getFirst("X-Forwarded-For"))));
    }

    static String resolveClientIp(InetSocketAddress remoteAddress, String forwardedFor) {
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        if (remoteAddress != null && remoteAddress.getAddress() != null) {
            return remoteAddress.getAddress().getHostAddress();
        }
        return "anonymous";
    }
}
