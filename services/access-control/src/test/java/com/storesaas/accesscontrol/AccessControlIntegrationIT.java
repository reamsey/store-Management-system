package com.storesaas.accesscontrol;

import com.storesaas.accesscontrol.assignment.domain.StaffRoleAssignmentRepository;
import com.storesaas.accesscontrol.permission.domain.PermissionRepository;
import com.storesaas.accesscontrol.role.domain.RoleRepository;
import com.storesaas.accesscontrol.staff.domain.StaffMemberRepository;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.JdbcProcessedEventStore;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.platform.event.ProcessedEventStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AccessControlIntegrationIT extends AbstractIntegrationTest {

    @Autowired
    private PermissionRepository permissionRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private StaffRoleAssignmentRepository assignmentRepository;

    @Autowired
    private StaffMemberRepository staffMemberRepository;

    @Autowired
    private KafkaEventPublisher kafkaEventPublisher;

    @Autowired
    private ProcessedEventStore processedEventStore;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void runsFlywayMigrationsAndConsumesBusinessAndUserEventsIdempotently() throws Exception {
        assertThat(postgres.isRunning()).isTrue();
        assertThat(kafka.isRunning()).isTrue();
        assertThat(processedEventStore).isInstanceOf(JdbcProcessedEventStore.class);
        assertThat(permissionRepository.findAllByOrderByCodeAsc()).hasSize(28);

        String businessId = "biz-ac-pg-1";
        UUID branchId = UUID.randomUUID();
        UUID businessEventId = UUID.randomUUID();

        EventEnvelope<Map<String, Object>> businessCreated = new EventEnvelope<>(
                businessEventId,
                "business.created.v1",
                1,
                Instant.now(),
                businessId,
                "corr-ac-it-1",
                Map.of(
                        "businessRecordId", UUID.randomUUID().toString(),
                        "businessId", businessId,
                        "name", "Bayon Market",
                        "defaultCurrency", "USD",
                        "status", "ACTIVE",
                        "ownerUserId", "kc-owner-it-1",
                        "ownerName", "Bayon Owner",
                        "ownerEmail", "owner@bayon.kh",
                        "defaultBranchId", branchId.toString(),
                        "occurredAt", Instant.now().toString()));

        kafkaEventPublisher.publish("business.events", businessCreated).get();
        // Publish duplicate event with same eventId to verify idempotency
        kafkaEventPublisher.publish("business.events", businessCreated).get();

        EventEnvelope<Map<String, Object>> userCreated = new EventEnvelope<>(
                UUID.randomUUID(),
                "user.created.v1",
                1,
                Instant.now(),
                businessId,
                "corr-ac-it-2",
                Map.of(
                        "userProfileId", UUID.randomUUID().toString(),
                        "keycloakUserId", "kc-cashier-it-1",
                        "username", "sok.cashier",
                        "name", "Sok Cashier",
                        "email", "sok@bayon.kh",
                        "status", "ACTIVE",
                        "branchIds", List.of(branchId.toString()),
                        "occurredAt", Instant.now().toString()));

        kafkaEventPublisher.publish("user.events", userCreated).get();

        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        while (System.nanoTime() < deadline) {
            try (var _ = TenantContext.openScope(businessId)) {
                if (roleRepository.findByCodeIgnoreCase("OWNER").isPresent()
                        && !assignmentRepository.findEffectiveAssignments("kc-owner-it-1", null).isEmpty()
                        && staffMemberRepository.findByKeycloakUserId("kc-cashier-it-1").isPresent()) {
                    break;
                }
            }
            Thread.sleep(250);
        }

        try (var _ = TenantContext.openScope(businessId)) {
            assertThat(roleRepository.findByCodeIgnoreCase("OWNER")).isPresent();
            assertThat(roleRepository.findByCodeIgnoreCase("MANAGER")).isPresent();
            assertThat(roleRepository.findByCodeIgnoreCase("CASHIER")).isPresent();
            assertThat(roleRepository.findByCodeIgnoreCase("STOCK_KEEPER")).isPresent();
            assertThat(roleRepository.findByCodeIgnoreCase("ACCOUNTANT")).isPresent();
            assertThat(assignmentRepository.findEffectiveAssignments("kc-owner-it-1", null))
                    .hasSize(1);
            assertThat(staffMemberRepository.findByKeycloakUserId("kc-cashier-it-1")).isPresent();
            Integer processedCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM processed_events WHERE event_id = ?",
                    Integer.class,
                    businessEventId);
            assertThat(processedCount).isEqualTo(1);
        }
    }
}
