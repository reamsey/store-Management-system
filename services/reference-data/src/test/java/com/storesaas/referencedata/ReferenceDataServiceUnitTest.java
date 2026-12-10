package com.storesaas.referencedata;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.referencedata.common.domain.ReferenceDataErrorCode;
import com.storesaas.referencedata.exchangerate.api.ExchangeRateDtos.CreateExchangeRateRequest;
import com.storesaas.referencedata.exchangerate.application.ExchangeRateCacheReader;
import com.storesaas.referencedata.exchangerate.application.ExchangeRateMapper;
import com.storesaas.referencedata.exchangerate.application.ExchangeRateService;
import com.storesaas.referencedata.exchangerate.domain.ExchangeRate;
import com.storesaas.referencedata.exchangerate.domain.ExchangeRateRepository;
import com.storesaas.referencedata.exchangerate.infrastructure.ExchangeRateChangedPayload;
import com.storesaas.referencedata.exchangerate.infrastructure.ExchangeRateEventPublisher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReferenceDataServiceUnitTest {

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void rejectsIdenticalFromAndToCurrenciesForExchangeRate() {
        ExchangeRateRepository repository = mock(ExchangeRateRepository.class);
        ExchangeRateMapper mapper = Mappers.getMapper(ExchangeRateMapper.class);
        ExchangeRateCacheReader cacheReader = mock(ExchangeRateCacheReader.class);
        ExchangeRateEventPublisher publisher = mock(ExchangeRateEventPublisher.class);
        ExchangeRateService service = new ExchangeRateService(repository, mapper, cacheReader, publisher);

        assertThatThrownBy(() -> service.create(new CreateExchangeRateRequest(
                "USD", "usd", BigDecimal.ONE, LocalDate.of(2026, 12, 9), true)))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ReferenceDataErrorCode.EXCHANGE_RATE_INVALID_PAIR));
    }

    @Test
    @SuppressWarnings("unchecked")
    void publishesVersionedExchangeRateChangedEvent() {
        KafkaEventPublisher kafkaPublisher = mock(KafkaEventPublisher.class);
        ObjectProvider<KafkaEventPublisher> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(kafkaPublisher);

        ExchangeRateEventPublisher publisher = new ExchangeRateEventPublisher(provider, "reference-data.events");
        ExchangeRate rate = new ExchangeRate();
        rate.setId(UUID.randomUUID());
        rate.setBusinessId("biz-ref-1");
        rate.setFromCurrency("USD");
        rate.setToCurrency("KHR");
        rate.setRate(new BigDecimal("4100.000000"));
        rate.setEffectiveDate(LocalDate.of(2026, 12, 9));
        rate.setActive(true);

        publisher.publishChanged(rate);

        ArgumentCaptor<EventEnvelope<ExchangeRateChangedPayload>> captor =
                ArgumentCaptor.forClass(EventEnvelope.class);
        verify(kafkaPublisher).publish(eq("reference-data.events"), captor.capture());
        assertThat(captor.getValue().type()).isEqualTo(ExchangeRateEventPublisher.EVENT_EXCHANGE_RATE_CHANGED);
        assertThat(captor.getValue().version()).isEqualTo(1);
        assertThat(captor.getValue().businessId()).isEqualTo("biz-ref-1");
        assertThat(captor.getValue().payload().rate()).isEqualByComparingTo("4100.000000");
    }
}
