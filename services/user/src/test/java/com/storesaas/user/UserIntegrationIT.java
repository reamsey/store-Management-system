package com.storesaas.user;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.user.user.api.UserDtos.CreateUserRequest;
import com.storesaas.user.user.api.UserDtos.UserResponse;
import com.storesaas.user.user.application.UserService;
import com.storesaas.user.user.domain.UserProfileRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserIntegrationIT extends AbstractIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserProfileRepository userRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void appliesFlywayMigrationsAndIsolatesUsersAcrossTenants() {
        assertThat(postgres.isRunning()).isTrue();
        assertThat(kafka.isRunning()).isTrue();

        UUID branchId = UUID.randomUUID();
        UserResponse biz1User;
        try (var _ = TenantContext.openScope("biz-user-pg-1")) {
            biz1User = userService.create(new CreateUserRequest(
                    "vanna.stock",
                    "Vanna Stock",
                    "vanna@store1.kh",
                    "+85512000111",
                    "Password123!",
                    null,
                    List.of(branchId),
                    branchId));
        }

        transactionTemplate.executeWithoutResult(status -> {
            try (var _ = TenantContext.openScope("biz-user-pg-2")) {
                assertThat(userRepository.findAll()).isEmpty();
                assertThat(userRepository.findById(biz1User.id())).isEmpty();
                assertThat(userRepository.existsById(biz1User.id())).isFalse();
            }
        });

        try (var _ = TenantContext.openScope("biz-user-pg-2")) {
            assertThatThrownBy(() -> userService.create(new CreateUserRequest(
                    "vanna.other",
                    "Vanna Duplicate",
                    "vanna@store1.kh",
                    null,
                    "Password123!",
                    null,
                    List.of(),
                    null)))
                    .isInstanceOf(BusinessException.class);
        }
    }
}
