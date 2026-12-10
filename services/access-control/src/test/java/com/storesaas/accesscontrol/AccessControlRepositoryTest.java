package com.storesaas.accesscontrol;

import com.storesaas.accesscontrol.assignment.domain.StaffRoleAssignment;
import com.storesaas.accesscontrol.assignment.domain.StaffRoleAssignmentRepository;
import com.storesaas.accesscontrol.permission.domain.Permission;
import com.storesaas.accesscontrol.permission.domain.PermissionRepository;
import com.storesaas.accesscontrol.role.domain.Role;
import com.storesaas.accesscontrol.role.domain.RoleRepository;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.database.PlatformDatabaseAutoConfiguration;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(PlatformDatabaseAutoConfiguration.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:access_control_repo_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false"
})
class AccessControlRepositoryTest {

    @Autowired
    private PermissionRepository permissionRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private StaffRoleAssignmentRepository assignmentRepository;

    @Autowired
    private EntityManager entityManager;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void isolatesRolesAndAssignmentsByBusinessIdIncludingFindById() {
        Permission salesRead = new Permission();
        salesRead.setCode("sales:read");
        salesRead.setResource("sales");
        salesRead.setAction("read");
        salesRead = permissionRepository.saveAndFlush(salesRead);

        UUID biz1RoleId;
        UUID biz1AssignmentId;
        try (var _ = TenantContext.openScope("biz-ac-1")) {
            Role role = new Role();
            role.setCode("SUPERVISOR");
            role.setName("Supervisor");
            role.setPermissions(Set.of(salesRead));
            role = roleRepository.saveAndFlush(role);
            biz1RoleId = role.getId();

            StaffRoleAssignment assignment = new StaffRoleAssignment();
            assignment.setUserId("staff-ac-1");
            assignment.setRole(role);
            assignment.setActive(true);
            assignment = assignmentRepository.saveAndFlush(assignment);
            biz1AssignmentId = assignment.getId();
        }

        try (var _ = TenantContext.openScope("biz-ac-2")) {
            Role role2 = new Role();
            role2.setCode("SUPERVISOR");
            role2.setName("Supervisor Two");
            role2.setPermissions(Set.of(salesRead));
            roleRepository.saveAndFlush(role2);

            entityManager.clear();

            assertThat(roleRepository.findById(biz1RoleId)).isEmpty();
            assertThat(roleRepository.existsById(biz1RoleId)).isFalse();
            assertThat(roleRepository.findAll()).extracting(Role::getName).containsExactly("Supervisor Two");
            assertThat(assignmentRepository.findById(biz1AssignmentId)).isEmpty();
            assertThat(assignmentRepository.findEffectiveAssignments("staff-ac-1", null)).isEmpty();
        }
    }
}
