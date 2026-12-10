package com.storesaas.platform.event;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

/**
 * JDBC-backed {@link ProcessedEventStore} persisting processed event IDs into the {@code processed_events} table.
 */
public class JdbcProcessedEventStore implements ProcessedEventStore {

    private static final String INSERT_SQL =
            "INSERT INTO processed_events (event_id, event_type, processed_at) VALUES (?, ?, ?)";

    private final JdbcTemplate jdbcTemplate;

    public JdbcProcessedEventStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public boolean markIfUnprocessed(UUID eventId, String eventType, Instant processedAt) {
        try {
            jdbcTemplate.update(INSERT_SQL, eventId, eventType, Timestamp.from(processedAt));
            return true;
        } catch (DuplicateKeyException ignored) {
            return false;
        }
    }
}
