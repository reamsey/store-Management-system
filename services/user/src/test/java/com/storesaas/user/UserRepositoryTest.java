package com.storesaas.user;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.database.PlatformDatabaseAutoConfiguration;
import com.storesaas.user.user.domain.BranchAssignment;
import com.storesaas.user.user.domain.BranchAssignmentRepository;
import com.storesaas.user.user.domain.UserProfile;
import com.storesaas.user.user.domain.UserProfileRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(PlatformDatabaseAutoConfiguration.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:user_repo_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false"
})
class UserRepositoryTest {

    @Autowired
    private UserProfileRepository userRepository;

    @Autowired
    private BranchAssignmentRepository branchAssignmentRepository;

    @Autowired
    private EntityManager entityManager;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void isolatesUsersByBusinessIdWhileEnforcingGlobalEmailUniqueness() {
        UUID biz1UserId;
        try (var _ = TenantContext.openScope("biz-user-h2-1")) {
            UserProfile user = new UserProfile();
            user.setKeycloakUserId("kc-h2-1");
            user.setUsername("cashier1");
            user.setName("Cashier One");
            user.setEmail("cashier1@store.kh");
            user = userRepository.saveAndFlush(user);
            biz1UserId = user.getId();

            BranchAssignment ba = new BranchAssignment();
            ba.setUserProfileId(biz1UserId);
            ba.setBranchId(UUID.randomUUID());
            ba.setPrimaryBranch(true);
            branchAssignmentRepository.saveAndFlush(ba);
        }

        try (var _ = TenantContext.openScope("biz-user-h2-2")) {
            UserProfile user2 = new UserProfile();
            user2.setKeycloakUserId("kc-h2-2");
            user2.setUsername("cashier2");
            user2.setName("Cashier Two");
            user2.setEmail("cashier2@store.kh");
            userRepository.saveAndFlush(user2);

            entityManager.clear();

            assertThat(userRepository.findById(biz1UserId)).isEmpty();
            assertThat(userRepository.existsById(biz1UserId)).isFalse();
            assertThat(userRepository.findAll()).extracting(UserProfile::getUsername).containsExactly("cashier2");
            assertThat(branchAssignmentRepository.findByUserProfileId(biz1UserId)).isEmpty();
            assertThat(userRepository.existsGloballyByEmail("CASHIER1@STORE.KH")).isTrue();
            assertThat(userRepository.existsGloballyByUsername("CASHIER1")).isTrue();
        }
    }
}
