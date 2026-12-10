package com.storesaas.accesscontrol.events.infrastructure;

import com.storesaas.accesscontrol.permission.domain.Permission;
import com.storesaas.accesscontrol.role.domain.Role;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.KafkaEventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Publishes {@code role.changed.v1} events after transaction commit.
 */
@Component
public class AccessControlEventPublisher {

    public static final String EVENT_ROLE_CHANGED = "role.changed.v1";

    private static final Logger log = LoggerFactory.getLogger(AccessControlEventPublisher.class);

    private final ObjectProvider<KafkaEventPublisher> kafkaEventPublisherProvider;
    private final String topic;

    public AccessControlEventPublisher(
            ObjectProvider<KafkaEventPublisher> kafkaEventPublisherProvider,
            @Value("${access-control.kafka.topics.role-changed:access-control.events}") String topic) {
        this.kafkaEventPublisherProvider = kafkaEventPublisherProvider;
        this.topic = topic;
    }

    public void publishRoleChanged(Role role, String changeType, String targetUserId, UUID branchId) {
        KafkaEventPublisher publisher = kafkaEventPublisherProvider.getIfAvailable();
        if (publisher == null) {
            log.debug("KafkaEventPublisher unavailable; skipping {} for role {}", EVENT_ROLE_CHANGED, role.getCode());
            return;
        }
        String businessId = role.getBusinessId() != null
                ? role.getBusinessId()
                : TenantContext.requireBusinessId();
        List<String> permissionCodes = role.getPermissions().stream()
                .map(Permission::getCode)
                .sorted()
                .toList();
        RoleChangedPayload payload = new RoleChangedPayload(
                role.getId(),
                role.getCode(),
                role.getName(),
                changeType,
                permissionCodes,
                targetUserId,
                branchId,
                Instant.now());
        EventEnvelope<RoleChangedPayload> envelope = EventEnvelope.of(EVENT_ROLE_CHANGED, 1, businessId, payload);

        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    publisher.publish(topic, envelope);
                }
            });
        } else {
            publisher.publish(topic, envelope);
        }
    }
}
