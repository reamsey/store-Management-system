package com.storesaas.platform.database;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class DatabaseConventionsTest {

    @Test
    void validatesFlywayVersionedFilenames() {
        assertThat(FlywayConventions.isValidVersionedFilename("V1__init_schema.sql")).isTrue();
        assertThat(FlywayConventions.isValidVersionedFilename("V2_1__add_business_id_index.sql")).isTrue();
        assertThat(FlywayConventions.isValidVersionedFilename("V1_init.sql")).isFalse();
        assertThat(FlywayConventions.isValidVersionedFilename("init.sql")).isFalse();
    }

    @Test
    void resolvesAuditorOrFallsBackToSystem() {
        PlatformAuditorAware present = new PlatformAuditorAware(() -> Optional.of("user-123"));
        PlatformAuditorAware missing = new PlatformAuditorAware(Optional::empty);

        assertThat(present.getCurrentAuditor()).contains("user-123");
        assertThat(missing.getCurrentAuditor()).contains("system");
    }
}
