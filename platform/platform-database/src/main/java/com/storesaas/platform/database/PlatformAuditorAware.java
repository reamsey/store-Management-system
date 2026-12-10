package com.storesaas.platform.database;

import org.springframework.data.domain.AuditorAware;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Resolves the current actor identifier for {@code @CreatedBy} and {@code @LastModifiedBy} JPA auditing.
 */
public class PlatformAuditorAware implements AuditorAware<String> {

    private static final String DEFAULT_AUDITOR = "system";

    private final Supplier<Optional<String>> actorSupplier;

    public PlatformAuditorAware(Supplier<Optional<String>> actorSupplier) {
        this.actorSupplier = actorSupplier;
    }

    @Override
    public Optional<String> getCurrentAuditor() {
        return actorSupplier.get()
                .filter(s -> !s.isBlank())
                .or(() -> Optional.of(DEFAULT_AUDITOR));
    }
}
