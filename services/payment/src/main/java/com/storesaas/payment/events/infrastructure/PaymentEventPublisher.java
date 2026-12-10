package com.storesaas.payment.events.infrastructure;

import com.storesaas.payment.events.infrastructure.PaymentEventPayloads.PaymentEventPayload;
import com.storesaas.payment.events.infrastructure.PaymentEventPayloads.RefundEventPayload;
import com.storesaas.payment.payment.domain.Payment;
import com.storesaas.payment.payment.domain.Refund;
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

@Component
public class PaymentEventPublisher {

    public static final String EVENT_PAYMENT_COMPLETED = "payment.payment-completed.v1";
    public static final String EVENT_PAYMENT_FAILED = "payment.payment-failed.v1";
    public static final String EVENT_REFUND_COMPLETED = "payment.refund-completed.v1";

    private static final Logger log = LoggerFactory.getLogger(PaymentEventPublisher.class);

    private final ObjectProvider<KafkaEventPublisher> publisherProvider;
    private final String topic;

    public PaymentEventPublisher(
            ObjectProvider<KafkaEventPublisher> publisherProvider,
            @Value("${payment.kafka.topic:payment.events}") String topic) {
        this.publisherProvider = publisherProvider;
        this.topic = topic;
    }

    public void publishCompleted(Payment payment) {
        publishPaymentEvent(EVENT_PAYMENT_COMPLETED, payment);
    }

    public void publishFailed(Payment payment) {
        publishPaymentEvent(EVENT_PAYMENT_FAILED, payment);
    }

    public void publishRefundCompleted(Payment payment, Refund refund) {
        RefundEventPayload payload = new RefundEventPayload(
                refund.getId(),
                payment.getId(),
                payment.getReferenceId(),
                payment.getReferenceType(),
                refund.getAmount(),
                payment.getRefundedAmount(),
                refund.getCurrency(),
                refund.getReason(),
                Instant.now());
        publishAfterCommit(EVENT_REFUND_COMPLETED, payment.getBusinessId(), payload);
    }

    private void publishPaymentEvent(String eventType, Payment payment) {
        PaymentEventPayload payload = new PaymentEventPayload(
                payment.getId(),
                payment.getPaymentNumber(),
                payment.getMethod(),
                payment.getStatus(),
                payment.getDirection(),
                payment.getReferenceType(),
                payment.getReferenceId(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getExternalReference(),
                payment.getFailureReason(),
                Instant.now());
        publishAfterCommit(eventType, payment.getBusinessId(), payload);
    }

    private <T> void publishAfterCommit(String eventType, String businessId, T payload) {
        KafkaEventPublisher publisher = publisherProvider.getIfAvailable();
        if (publisher == null) {
            log.debug("KafkaEventPublisher unavailable; skipping {}", eventType);
            return;
        }
        String tenantId = businessId != null ? businessId : TenantContext.requireBusinessId();
        EventEnvelope<T> envelope = EventEnvelope.of(eventType, 1, tenantId, payload);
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
