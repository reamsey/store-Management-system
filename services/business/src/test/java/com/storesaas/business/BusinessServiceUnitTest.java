package com.storesaas.business;

import com.storesaas.business.branch.application.BranchMapper;
import com.storesaas.business.branch.application.BranchService;
import com.storesaas.business.branch.domain.Branch;
import com.storesaas.business.branch.domain.BranchRepository;
import com.storesaas.business.branch.domain.BranchStatus;
import com.storesaas.business.business.domain.Business;
import com.storesaas.business.business.domain.BusinessStatus;
import com.storesaas.business.business.infrastructure.BranchCreatedPayload;
import com.storesaas.business.business.infrastructure.BusinessEventPayload;
import com.storesaas.business.business.infrastructure.BusinessEventPublisher;
import com.storesaas.business.common.domain.BusinessErrorCode;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.platform.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BusinessServiceUnitTest {

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void forbidsDeletingHeadquartersBranch() {
        BranchRepository repository = mock(BranchRepository.class);
        BranchMapper mapper = Mappers.getMapper(BranchMapper.class);
        BusinessEventPublisher publisher = mock(BusinessEventPublisher.class);
        BranchService service = new BranchService(repository, mapper, publisher);

        UUID branchId = UUID.randomUUID();
        Branch hq = new Branch();
        hq.setId(branchId);
        hq.setCode("HQ");
        hq.setHeadquarters(true);
        when(repository.findById(branchId)).thenReturn(Optional.of(hq));

        assertThatThrownBy(() -> service.delete(branchId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(BusinessErrorCode.BRANCH_HQ_DELETE_FORBIDDEN));
    }

    @Test
    @SuppressWarnings("unchecked")
    void publishesBusinessAndBranchLifecycleEvents() {
        KafkaEventPublisher kafkaPublisher = mock(KafkaEventPublisher.class);
        ObjectProvider<KafkaEventPublisher> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(kafkaPublisher);

        BusinessEventPublisher publisher = new BusinessEventPublisher(provider, "business.events");

        Business business = new Business();
        business.setId(UUID.randomUUID());
        business.setBusinessId("biz-evt-1");
        business.setName("Phnom Penh Mart");
        business.setDefaultCurrency("USD");
        business.setStatus(BusinessStatus.TRIAL);
        business.setOwnerName("Sokha");
        business.setOwnerEmail("sokha@mart.kh");

        Branch branch = new Branch();
        branch.setId(UUID.randomUUID());
        branch.setBusinessId("biz-evt-1");
        branch.setCode("HQ");
        branch.setName("Main Branch");
        branch.setHeadquarters(true);
        branch.setStatus(BranchStatus.ACTIVE);

        publisher.publishBusinessCreated(business, branch.getId());
        publisher.publishBranchCreated(branch);

        ArgumentCaptor<EventEnvelope<Object>> captor = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(kafkaPublisher, times(2)).publish(eq("business.events"), captor.capture());

        EventEnvelope<Object> bizEvent = captor.getAllValues().get(0);
        assertThat(bizEvent.type()).isEqualTo(BusinessEventPublisher.EVENT_BUSINESS_CREATED);
        assertThat(bizEvent.businessId()).isEqualTo("biz-evt-1");
        assertThat(((BusinessEventPayload) bizEvent.payload()).defaultBranchId()).isEqualTo(branch.getId());

        EventEnvelope<Object> branchEvent = captor.getAllValues().get(1);
        assertThat(branchEvent.type()).isEqualTo(BusinessEventPublisher.EVENT_BRANCH_CREATED);
        assertThat(((BranchCreatedPayload) branchEvent.payload()).code()).isEqualTo("HQ");
    }
}
