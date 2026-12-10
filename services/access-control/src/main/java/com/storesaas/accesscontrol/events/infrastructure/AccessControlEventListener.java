package com.storesaas.accesscontrol.events.infrastructure;

import com.storesaas.accesscontrol.assignment.application.AssignmentService;
import com.storesaas.accesscontrol.role.application.RoleService;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.IdempotentEventConsumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

/**
 * Consumes {@code business.created.v1} and {@code user.created.v1} / {@code user.disabled.v1}
 * using {@link IdempotentEventConsumer} deduplication.
 */
@Component
public class AccessControlEventListener {

    private static final Logger log = LoggerFactory.getLogger(AccessControlEventListener.class);

    private static final String EVENT_BUSINESS_CREATED = "business.created.v1";
    private static final String EVENT_USER_CREATED = "user.created.v1";
    private static final String EVENT_USER_DISABLED = "user.disabled.v1";

    private final ObjectMapper objectMapper;
    private final IdempotentEventConsumer idempotentConsumer;
    private final RoleService roleService;
    private final AssignmentService assignmentService;

    public AccessControlEventListener(
            ObjectMapper objectMapper,
            IdempotentEventConsumer idempotentConsumer,
            RoleService roleService,
            AssignmentService assignmentService) {
        this.objectMapper = objectMapper;
        this.idempotentConsumer = idempotentConsumer;
        this.roleService = roleService;
        this.assignmentService = assignmentService;
    }

    @KafkaListener(
            topics = "${access-control.kafka.topics.business:business.events}",
            groupId = "${spring.kafka.consumer.group-id:access-control-service}")
    public void onBusinessEvent(String rawMessage) {
        EventEnvelope<JsonNode> envelope = parseEnvelope(rawMessage);
        if (envelope == null || !EVENT_BUSINESS_CREATED.equals(envelope.type()) || envelope.businessId() == null) {
            return;
        }
        idempotentConsumer.consume(envelope, evt -> {
            JsonNode payload = evt.payload();
            String ownerUserId = IncomingEvents.textOrNull(payload, "ownerUserId");
            UUID defaultBranchId = IncomingEvents.uuidOrNull(payload, "defaultBranchId");
            roleService.bootstrapNewBusiness(ownerUserId, defaultBranchId);
            log.info("Bootstrapped default roles for business {}", evt.businessId());
        });
    }

    @KafkaListener(
            topics = "${access-control.kafka.topics.user:user.events}",
            groupId = "${spring.kafka.consumer.group-id:access-control-service}")
    public void onUserEvent(String rawMessage) {
        EventEnvelope<JsonNode> envelope = parseEnvelope(rawMessage);
        if (envelope == null || envelope.businessId() == null) {
            return;
        }
        if (!EVENT_USER_CREATED.equals(envelope.type()) && !EVENT_USER_DISABLED.equals(envelope.type())) {
            return;
        }
        idempotentConsumer.consume(envelope, evt -> {
            JsonNode payload = evt.payload();
            UUID userProfileId = IncomingEvents.uuidOrNull(payload, "userProfileId");
            String keycloakUserId = IncomingEvents.textOrNull(payload, "keycloakUserId");
            String username = IncomingEvents.textOrNull(payload, "username");
            String name = IncomingEvents.textOrNull(payload, "name");
            String email = IncomingEvents.textOrNull(payload, "email");
            String status = IncomingEvents.textOrNull(payload, "status");
            assignmentService.syncStaffMember(userProfileId, keycloakUserId, username, name, email, status);
            log.info("Synced staff member {} ({}) for business {}", keycloakUserId, evt.type(), evt.businessId());
        });
    }

    private EventEnvelope<JsonNode> parseEnvelope(String rawMessage) {
        if (rawMessage == null || rawMessage.isBlank()) {
            return null;
        }
        JsonNode root = objectMapper.readTree(rawMessage);
        UUID eventId = IncomingEvents.uuidOrNull(root, "eventId");
        String type = IncomingEvents.textOrNull(root, "type");
        if (eventId == null || type == null) {
            log.warn("Ignoring malformed event without eventId/type");
            return null;
        }
        int version = root.hasNonNull("version") ? root.get("version").asInt(1) : 1;
        String businessId = IncomingEvents.textOrNull(root, "businessId");
        String correlationId = IncomingEvents.textOrNull(root, "correlationId");
        JsonNode payload = root.get("payload");
        if (payload == null || payload.isNull()) {
            payload = objectMapper.createObjectNode();
        }
        return new EventEnvelope<>(
                eventId,
                type,
                version,
                IncomingEvents.instantOrNow(root, "occurredAt"),
                businessId,
                correlationId,
                payload);
    }
}
