package com.storesaas.accesscontrol;

import com.storesaas.accesscontrol.assignment.api.AssignmentDtos.AssignRoleRequest;
import com.storesaas.accesscontrol.assignment.api.AssignmentDtos.EffectivePermissionsDto;
import com.storesaas.accesscontrol.assignment.application.AssignmentMapper;
import com.storesaas.accesscontrol.assignment.application.AssignmentService;
import com.storesaas.accesscontrol.assignment.domain.StaffRoleAssignment;
import com.storesaas.accesscontrol.assignment.domain.StaffRoleAssignmentRepository;
import com.storesaas.accesscontrol.common.domain.AccessControlErrorCode;
import com.storesaas.accesscontrol.events.infrastructure.AccessControlEventListener;
import com.storesaas.accesscontrol.events.infrastructure.AccessControlEventPublisher;
import com.storesaas.accesscontrol.permission.application.PermissionCatalog;
import com.storesaas.accesscontrol.permission.domain.Permission;
import com.storesaas.accesscontrol.permission.domain.PermissionRepository;
import com.storesaas.accesscontrol.role.api.RoleDtos.CreateRoleRequest;
import com.storesaas.accesscontrol.role.api.RoleDtos.RoleDto;
import com.storesaas.accesscontrol.role.api.RoleDtos.UpdateRoleRequest;
import com.storesaas.accesscontrol.role.application.DefaultRoleCatalog;
import com.storesaas.accesscontrol.role.application.RoleMapper;
import com.storesaas.accesscontrol.role.application.RoleService;
import com.storesaas.accesscontrol.role.domain.Role;
import com.storesaas.accesscontrol.role.domain.RoleRepository;
import com.storesaas.accesscontrol.staff.domain.StaffMemberRepository;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.IdempotentEventConsumer;
import com.storesaas.platform.event.InMemoryProcessedEventStore;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.platform.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccessControlServiceUnitTest {

    private final RoleMapper roleMapper = Mappers.getMapper(RoleMapper.class);
    private final AssignmentMapper assignmentMapper = Mappers.getMapper(AssignmentMapper.class);

    @AfterEach
    void tearDown() {
        TenantContext.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    void seedsDefaultRolesAndAssignsOwnerRoleForNewBusiness() {
        RoleRepository roleRepository = mock(RoleRepository.class);
        PermissionRepository permissionRepository = mock(PermissionRepository.class);
        StaffRoleAssignmentRepository assignmentRepository = mock(StaffRoleAssignmentRepository.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<KafkaEventPublisher> publisherProvider = mock(ObjectProvider.class);
        KafkaEventPublisher kafkaPublisher = mock(KafkaEventPublisher.class);
        when(publisherProvider.getIfAvailable()).thenReturn(kafkaPublisher);

        List<Permission> catalogEntities = buildCatalogPermissions();
        when(permissionRepository.findAllByOrderByCodeAsc()).thenReturn(catalogEntities);
        when(permissionRepository.findByCodeIn(any())).thenAnswer(inv -> {
            Collection<String> codes = inv.getArgument(0);
            return catalogEntities.stream().filter(p -> codes.contains(p.getCode())).toList();
        });

        Map<String, Role> savedByCode = new LinkedHashMap<>();
        when(roleRepository.findByCodeIgnoreCase(any())).thenAnswer(inv -> {
            String code = inv.getArgument(0);
            return Optional.ofNullable(savedByCode.get(code.toUpperCase()));
        });
        when(roleRepository.save(any(Role.class))).thenAnswer(inv -> {
            Role role = inv.getArgument(0);
            if (role.getId() == null) {
                role.setId(UUID.randomUUID());
            }
            savedByCode.put(role.getCode(), role);
            return role;
        });
        when(assignmentRepository.existsActiveAssignment(eq("owner-1"), any(), eq(null))).thenReturn(false);

        PermissionCatalog permissionCatalog = new PermissionCatalog(permissionRepository);
        AccessControlEventPublisher eventPublisher = new AccessControlEventPublisher(publisherProvider, "access-control.events");
        RoleService roleService = new RoleService(roleRepository, permissionCatalog, assignmentRepository, roleMapper, eventPublisher);

        UUID defaultBranchId = UUID.randomUUID();
        try (var _ = TenantContext.openScope("biz-unit-1")) {
            roleService.bootstrapNewBusiness("owner-1", defaultBranchId);
        }

        assertThat(savedByCode.keySet()).containsExactlyInAnyOrder(
                DefaultRoleCatalog.ROLE_OWNER,
                DefaultRoleCatalog.ROLE_MANAGER,
                DefaultRoleCatalog.ROLE_CASHIER,
                DefaultRoleCatalog.ROLE_STOCK_KEEPER,
                DefaultRoleCatalog.ROLE_ACCOUNTANT);
        verify(assignmentRepository).save(any(StaffRoleAssignment.class));
        verify(kafkaPublisher).publish(eq("access-control.events"), any(EventEnvelope.class));
    }

    @Test
    void enforcesCustomRoleValidationAndSystemRoleLock() {
        RoleRepository roleRepository = mock(RoleRepository.class);
        PermissionRepository permissionRepository = mock(PermissionRepository.class);
        StaffRoleAssignmentRepository assignmentRepository = mock(StaffRoleAssignmentRepository.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<KafkaEventPublisher> publisherProvider = mock(ObjectProvider.class);
        when(publisherProvider.getIfAvailable()).thenReturn(null);

        List<Permission> catalogEntities = buildCatalogPermissions();
        when(permissionRepository.findAllByOrderByCodeAsc()).thenReturn(catalogEntities);
        when(permissionRepository.findByCodeIn(any())).thenAnswer(inv -> {
            Collection<String> codes = inv.getArgument(0);
            return catalogEntities.stream().filter(p -> codes.contains(p.getCode())).toList();
        });

        PermissionCatalog permissionCatalog = new PermissionCatalog(permissionRepository);
        AccessControlEventPublisher eventPublisher = new AccessControlEventPublisher(publisherProvider, "access-control.events");
        RoleService roleService = new RoleService(roleRepository, permissionCatalog, assignmentRepository, roleMapper, eventPublisher);

        when(roleRepository.existsByCodeIgnoreCase("CASHIER")).thenReturn(true);
        when(roleRepository.existsByCodeIgnoreCase("SUPERVISOR")).thenReturn(false);
        when(roleRepository.save(any(Role.class))).thenAnswer(inv -> {
            Role role = inv.getArgument(0);
            role.setId(UUID.randomUUID());
            return role;
        });

        try (var _ = TenantContext.openScope("biz-unit-2")) {
            assertThatThrownBy(() -> roleService.createCustomRole(new CreateRoleRequest(
                    "CASHIER", "Duplicate", null, List.of("sales:read"))))
                    .isInstanceOf(BusinessException.class)
                    .extracting(e -> ((BusinessException) e).getErrorCode())
                    .isEqualTo(AccessControlErrorCode.ROLE_CODE_EXISTS);

            assertThatThrownBy(() -> roleService.createCustomRole(new CreateRoleRequest(
                    "SUPERVISOR", "Supervisor", null, List.of("unknown:perm"))))
                    .isInstanceOf(BusinessException.class)
                    .extracting(e -> ((BusinessException) e).getErrorCode())
                    .isEqualTo(AccessControlErrorCode.PERMISSION_NOT_FOUND);

            RoleDto created = roleService.createCustomRole(new CreateRoleRequest(
                    "supervisor", "Shift Supervisor", "Handles shift overrides", List.of("sales:write", "sales:read")));
            assertThat(created.code()).isEqualTo("SUPERVISOR");
            assertThat(created.systemRole()).isFalse();
            assertThat(created.permissionCodes()).containsExactly("sales:read", "sales:write");

            Role systemRole = new Role();
            systemRole.setId(UUID.randomUUID());
            systemRole.setBusinessId("biz-unit-2");
            systemRole.setCode("OWNER");
            systemRole.setName("Owner");
            systemRole.setSystemRole(true);
            systemRole.setActive(true);
            when(roleRepository.findById(systemRole.getId())).thenReturn(Optional.of(systemRole));

            assertThatThrownBy(() -> roleService.updateRole(
                    systemRole.getId(),
                    new UpdateRoleRequest("Owner", null, false, List.of("sales:read"))))
                    .isInstanceOf(BusinessException.class)
                    .extracting(e -> ((BusinessException) e).getErrorCode())
                    .isEqualTo(AccessControlErrorCode.SYSTEM_ROLE_LOCKED);
        }
    }

    @Test
    void preventsManagerEscalatingOwnerAndMergesEffectivePermissions() {
        StaffRoleAssignmentRepository assignmentRepository = mock(StaffRoleAssignmentRepository.class);
        RoleRepository roleRepository = mock(RoleRepository.class);
        StaffMemberRepository staffMemberRepository = mock(StaffMemberRepository.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<KafkaEventPublisher> publisherProvider = mock(ObjectProvider.class);
        when(publisherProvider.getIfAvailable()).thenReturn(null);

        AccessControlEventPublisher eventPublisher = new AccessControlEventPublisher(publisherProvider, "access-control.events");
        AssignmentService assignmentService = new AssignmentService(
                assignmentRepository, roleRepository, staffMemberRepository, assignmentMapper, eventPublisher);

        UUID ownerRoleId = UUID.randomUUID();
        Role ownerRole = new Role();
        ownerRole.setId(ownerRoleId);
        ownerRole.setCode("OWNER");
        ownerRole.setName("Owner");
        ownerRole.setActive(true);
        when(roleRepository.findById(ownerRoleId)).thenReturn(Optional.of(ownerRole));

        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("manager-1", null, "ROLE_MANAGER"));

        try (var _ = TenantContext.openScope("biz-unit-3")) {
            assertThatThrownBy(() -> assignmentService.assignRole(new AssignRoleRequest("staff-1", ownerRoleId, null)))
                    .isInstanceOf(BusinessException.class)
                    .extracting(e -> ((BusinessException) e).getErrorCode())
                    .isEqualTo(AccessControlErrorCode.FORBIDDEN_ROLE_ASSIGNMENT);

            Permission readSales = permission("sales:read");
            Permission writeSales = permission("sales:write");
            Role cashierRole = new Role();
            cashierRole.setId(UUID.randomUUID());
            cashierRole.setCode("CASHIER");
            cashierRole.setActive(true);
            cashierRole.setPermissions(Set.of(readSales, writeSales));

            StaffRoleAssignment assignment = new StaffRoleAssignment();
            assignment.setUserId("cashier-1");
            assignment.setRole(cashierRole);
            assignment.setActive(true);

            UUID branchId = UUID.randomUUID();
            when(assignmentRepository.findEffectiveAssignments("cashier-1", branchId))
                    .thenReturn(List.of(assignment));

            Jwt jwt = Jwt.withTokenValue("tok")
                    .header("alg", "none")
                    .subject("cashier-1")
                    .claim("business_id", "biz-unit-3")
                    .issuedAt(Instant.now())
                    .expiresAt(Instant.now().plusSeconds(300))
                    .build();
            SecurityContextHolder.getContext().setAuthentication(
                    new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_CASHIER"))));

            EffectivePermissionsDto effective = assignmentService.getEffectivePermissionsForCurrentUser(branchId);
            assertThat(effective.userId()).isEqualTo("cashier-1");
            assertThat(effective.businessId()).isEqualTo("biz-unit-3");
            assertThat(effective.roles()).containsExactly("CASHIER");
            assertThat(effective.permissions()).containsExactly("sales:read", "sales:write");
        }
    }

    @Test
    void deduplicatesDuplicateKafkaBusinessAndUserEvents() {
        RoleService roleService = mock(RoleService.class);
        AssignmentService assignmentService = mock(AssignmentService.class);
        IdempotentEventConsumer idempotentConsumer = new IdempotentEventConsumer(new InMemoryProcessedEventStore());
        AccessControlEventListener listener = new AccessControlEventListener(
                new ObjectMapper(),
                idempotentConsumer,
                roleService,
                assignmentService);

        UUID eventId = UUID.randomUUID();
        String businessEvent = """
                {
                  "eventId": "%s",
                  "type": "business.created.v1",
                  "version": 1,
                  "occurredAt": "2026-12-10T01:00:00Z",
                  "businessId": "biz-evt-1",
                  "payload": {
                    "ownerUserId": "owner-evt-1",
                    "defaultBranchId": "11111111-1111-1111-1111-111111111111"
                  }
                }
                """.formatted(eventId);

        listener.onBusinessEvent(businessEvent);
        listener.onBusinessEvent(businessEvent);

        verify(roleService, times(1)).bootstrapNewBusiness(
                "owner-evt-1",
                UUID.fromString("11111111-1111-1111-1111-111111111111"));
    }

    private List<Permission> buildCatalogPermissions() {
        return PermissionCatalog.DEFINITIONS.stream()
                .map(def -> {
                    Permission p = new Permission();
                    p.setId(UUID.randomUUID());
                    p.setCode(def.code());
                    p.setResource(def.resource());
                    p.setAction(def.action());
                    p.setDescription(def.description());
                    return p;
                })
                .toList();
    }

    private Permission permission(String code) {
        String[] parts = code.split(":");
        Permission p = new Permission();
        p.setId(UUID.randomUUID());
        p.setCode(code);
        p.setResource(parts[0]);
        p.setAction(parts[1]);
        return p;
    }
}
