package com.storesaas.user;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.user.common.domain.UserErrorCode;
import com.storesaas.user.user.application.UserMapper;
import com.storesaas.user.user.application.UserService;
import com.storesaas.user.user.domain.BranchAssignmentRepository;
import com.storesaas.user.user.domain.UserProfile;
import com.storesaas.user.user.domain.UserProfileRepository;
import com.storesaas.user.user.domain.UserStatus;
import com.storesaas.user.user.infrastructure.KeycloakUserProvisioner;
import com.storesaas.user.user.infrastructure.UserEventPayload;
import com.storesaas.user.user.infrastructure.UserEventPublisher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceUnitTest {

    @AfterEach
    void tearDown() {
        TenantContext.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    void forbidsUserFromDisablingSelf() {
        UserProfileRepository userRepo = mock(UserProfileRepository.class);
        BranchAssignmentRepository branchRepo = mock(BranchAssignmentRepository.class);
        UserMapper mapper = Mappers.getMapper(UserMapper.class);
        KeycloakUserProvisioner provisioner = mock(KeycloakUserProvisioner.class);
        UserEventPublisher publisher = mock(UserEventPublisher.class);
        UserService service = new UserService(userRepo, branchRepo, mapper, provisioner, publisher);

        UUID userId = UUID.randomUUID();
        UserProfile self = new UserProfile();
        self.setId(userId);
        self.setKeycloakUserId("kc-self-1");
        self.setStatus(UserStatus.ACTIVE);
        when(userRepo.findById(userId)).thenReturn(Optional.of(self));

        Jwt jwt = Jwt.withTokenValue("tok")
                .header("alg", "none")
                .subject("kc-self-1")
                .claim("business_id", "biz-1")
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

        assertThatThrownBy(() -> service.disable(userId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(UserErrorCode.USER_SELF_DISABLE_FORBIDDEN));
    }

    @Test
    @SuppressWarnings("unchecked")
    void publishesVersionedUserCreatedAndDisabledEvents() {
        KafkaEventPublisher kafkaPublisher = mock(KafkaEventPublisher.class);
        ObjectProvider<KafkaEventPublisher> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(kafkaPublisher);

        UserEventPublisher publisher = new UserEventPublisher(provider, "user.events");
        UserProfile user = new UserProfile();
        user.setId(UUID.randomUUID());
        user.setBusinessId("biz-u-1");
        user.setKeycloakUserId("kc-u-1");
        user.setUsername("bopha");
        user.setName("Bopha");
        user.setEmail("bopha@store.kh");
        user.setStatus(UserStatus.ACTIVE);

        UUID branchId = UUID.randomUUID();
        publisher.publishCreated(user, List.of(branchId));

        ArgumentCaptor<EventEnvelope<UserEventPayload>> captor = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(kafkaPublisher).publish(eq("user.events"), captor.capture());
        assertThat(captor.getValue().type()).isEqualTo(UserEventPublisher.EVENT_USER_CREATED);
        assertThat(captor.getValue().businessId()).isEqualTo("biz-u-1");
        assertThat(captor.getValue().payload().branchIds()).containsExactly(branchId);
    }
}
