package com.storesaas.platform.database;

import jakarta.persistence.EntityManager;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/**
 * Auto-configuration enabling JPA auditing and multi-tenant {@code business_id} Hibernate filtering.
 */
@AutoConfiguration
@ConditionalOnClass(EntityManager.class)
@EnableAspectJAutoProxy
@EnableJpaAuditing(auditorAwareRef = "platformAuditorAware")
public class PlatformDatabaseAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(name = "platformAuditorAware")
    public AuditorAware<String> platformAuditorAware() {
        return new PlatformAuditorAware(SecurityContextAuditorSupplier.create());
    }

    @Bean
    @ConditionalOnMissingBean
    public TenantFilterSupport tenantFilterSupport(EntityManager entityManager) {
        return new TenantFilterSupport(entityManager);
    }

    @Bean
    @ConditionalOnMissingBean
    public TenantFilterAspect tenantFilterAspect(TenantFilterSupport tenantFilterSupport) {
        return new TenantFilterAspect(tenantFilterSupport);
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(SecurityContextHolder.class)
    static class SecurityContextAuditorSupplier {
        static java.util.function.Supplier<Optional<String>> create() {
            return () -> {
                try {
                    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                    if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
                        return Optional.ofNullable(auth.getName());
                    }
                } catch (NoClassDefFoundError ignored) {
                    // Spring Security is optional for non-web workers
                }
                return Optional.empty();
            };
        }
    }
}
