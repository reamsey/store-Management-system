package com.storesaas.accesscontrol.events.infrastructure;

import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.UUID;

/**
 * Inbound event parsing helpers decoupled from producer-side Java classes.
 */
public final class IncomingEvents {

    private IncomingEvents() {
    }

    public static UUID uuidOrNull(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull() || value.asString("").isBlank()) {
            return null;
        }
        return UUID.fromString(value.asString());
    }

    public static String textOrNull(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        String text = value.asString();
        return text == null || text.isBlank() ? null : text;
    }

    public static Instant instantOrNow(JsonNode node, String field) {
        String text = textOrNull(node, field);
        if (text == null) {
            return Instant.now();
        }
        return Instant.parse(text);
    }
}
