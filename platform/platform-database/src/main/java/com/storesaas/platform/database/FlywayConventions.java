package com.storesaas.platform.database;

import java.util.regex.Pattern;

/**
 * Shared Flyway migration naming and schema safety conventions.
 * Services must manage all DDL exclusively via Flyway with {@code ddl-auto=validate}.
 */
public final class FlywayConventions {

    public static final String MIGRATION_LOCATION = "classpath:db/migration";
    public static final String DDL_AUTO_POLICY = "validate";
    public static final Pattern VERSIONED_MIGRATION_PATTERN =
            Pattern.compile("^V\\d+(?:_\\d+)*__[a-z0-9_]+\\.sql$");

    private FlywayConventions() {
    }

    public static boolean isValidVersionedFilename(String filename) {
        return filename != null && VERSIONED_MIGRATION_PATTERN.matcher(filename).matches();
    }
}
