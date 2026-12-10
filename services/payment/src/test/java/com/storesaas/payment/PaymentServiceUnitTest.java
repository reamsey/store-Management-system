package com.storesaas.payment;

import com.storesaas.payment.common.domain.PaymentErrorCode;
import com.storesaas.payment.events.infrastructure.PaymentEventPublisher;
import com.storesaas.payment.payment.api.PaymentDtos.ConfirmPaymentRequest;
import com.storesaas.payment.payment.api.PaymentDtos.CreatePaymentRequest;
import com.storesaas.payment.payment.api.PaymentDtos.CreateRefundRequest;
import com.storesaas.payment.payment.api.PaymentDtos.PaymentDto;
import com.storesaas.payment.payment.application.PaymentMapper;
import com.storesaas.payment.payment.application.PaymentService;
import com.storesaas.payment.payment.domain.Payment;
import com.storesaas.payment.payment.domain.PaymentDirection;
import com.storesaas.payment.payment.domain.PaymentMethod;
import com.storesaas.payment.payment.domain.PaymentRepository;
import com.storesaas.payment.payment.domain.PaymentStatus;
import com.storesaas.payment.payment.domain.Refund;
import com.storesaas.payment.payment.domain.RefundRepository;
import com.storesaas.payment.payment.domain.SupplierPaymentRepository;
import com.storesaas.payment.payment.infrastructure.MockKhqrProvider;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.platform.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PaymentServiceUnitTest {

    private final PaymentMapper mapper = Mappers.getMapper(PaymentMapper.class);

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void processesCashKhqrBankTransferIdempotencyAndRefunds() {
        PaymentRepository paymentRepo = mock(PaymentRepository.class);
        RefundRepository refundRepo = mock(RefundRepository.class);
        SupplierPaymentRepository supplierRepo = mock(SupplierPaymentRepository.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<KafkaEventPublisher> publisherProvider = mock(ObjectProvider.class);
        KafkaEventPublisher kafkaPublisher = mock(KafkaEventPublisher.class);
        when(publisherProvider.getIfAvailable()).thenReturn(kafkaPublisher);

        PaymentEventPublisher eventPublisher = new PaymentEventPublisher(publisherProvider, "payment.events");
        PaymentService service = new PaymentService(
                paymentRepo, refundRepo, supplierRepo, List.of(new MockKhqrProvider()), mapper, eventPublisher);

        Payment[] holder = new Payment[1];
        when(paymentRepo.findByIdempotencyKey("idem-cash-1")).thenAnswer(inv -> Optional.ofNullable(holder[0]));
        when(paymentRepo.findById(any())).thenAnswer(inv -> Optional.ofNullable(holder[0]));
        when(paymentRepo.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            if (p.getId() == null) {
                p.setId(UUID.randomUUID());
            }
            holder[0] = p;
            return p;
        });
        when(refundRepo.save(any(Refund.class))).thenAnswer(inv -> {
            Refund r = inv.getArgument(0);
            r.setId(UUID.randomUUID());
            return r;
        });

        UUID saleId = UUID.randomUUID();
        try (var _ = TenantContext.openScope("biz-pay-u1")) {
            // Cash completes immediately + idempotent retry returns existing payment
            PaymentDto cash = service.createPayment(new CreatePaymentRequest(
                    "idem-cash-1", PaymentMethod.CASH, PaymentDirection.IN, "SALE", saleId,
                    new BigDecimal("20.00"), "USD", null));
            PaymentDto retry = service.createPayment(new CreatePaymentRequest(
                    "idem-cash-1", PaymentMethod.CASH, PaymentDirection.IN, "SALE", saleId,
                    new BigDecimal("20.00"), "USD", null));
            assertThat(cash.status()).isEqualTo(PaymentStatus.COMPLETED);
            assertThat(retry.id()).isEqualTo(cash.id());

            // Partial refund then exceeding refund fails
            service.createRefund(cash.id(), new CreateRefundRequest(new BigDecimal("8.00"), "Damaged item"));
            assertThat(holder[0].getStatus()).isEqualTo(PaymentStatus.PARTIALLY_REFUNDED);

            assertThatThrownBy(() -> service.createRefund(
                    cash.id(), new CreateRefundRequest(new BigDecimal("15.00"), "Too high")))
                    .isInstanceOf(BusinessException.class)
                    .extracting(e -> ((BusinessException) e).getErrorCode())
                    .isEqualTo(PaymentErrorCode.REFUND_EXCEEDS_AMOUNT);

            // KHQR starts PENDING with generated QR payload, then completes on confirm
            holder[0] = null;
            PaymentDto khqr = service.createPayment(new CreatePaymentRequest(
                    "idem-khqr-1", PaymentMethod.KHQR, PaymentDirection.IN, "SALE", saleId,
                    new BigDecimal("15.00"), "USD", null));
            assertThat(khqr.status()).isEqualTo(PaymentStatus.PENDING);
            assertThat(khqr.qrPayload()).contains("KHQR|BIZ=biz-pay-u1");

            PaymentDto confirmedKhqr = service.confirmPayment(khqr.id(), new ConfirmPaymentRequest("KHQR-TX-99"));
            assertThat(confirmedKhqr.status()).isEqualTo(PaymentStatus.COMPLETED);
            assertThat(confirmedKhqr.externalReference()).isEqualTo("KHQR-TX-99");

            // Bank Transfer with reference completes immediately
            holder[0] = null;
            PaymentDto bank = service.createPayment(new CreatePaymentRequest(
                    "idem-bank-1", PaymentMethod.BANK_TRANSFER, PaymentDirection.IN, "SALE", saleId,
                    new BigDecimal("100.00"), "USD", "ABA-REF-001"));
            assertThat(bank.status()).isEqualTo(PaymentStatus.COMPLETED);

            verify(kafkaPublisher, times(4)).publish(eq("payment.events"), any());
        }
    }
}
