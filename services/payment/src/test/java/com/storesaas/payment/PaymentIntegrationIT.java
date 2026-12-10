package com.storesaas.payment;

import com.storesaas.payment.payment.api.PaymentDtos.CreatePaymentRequest;
import com.storesaas.payment.payment.application.PaymentService;
import com.storesaas.payment.payment.domain.PaymentDirection;
import com.storesaas.payment.payment.domain.PaymentMethod;
import com.storesaas.payment.payment.domain.PaymentStatus;
import com.storesaas.platform.common.context.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentIntegrationIT extends AbstractIntegrationTest {

    @Autowired
    private PaymentService paymentService;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void runsFlywayMigrationsAndEnforcesIdempotentCashPaymentsInPostgres() {
        assertThat(postgres.isRunning()).isTrue();
        assertThat(kafka.isRunning()).isTrue();

        UUID saleId = UUID.randomUUID();
        try (var _ = TenantContext.openScope("biz-pay-pg-1")) {
            var p1 = paymentService.createPayment(new CreatePaymentRequest(
                    "pg-idem-1", PaymentMethod.CASH, PaymentDirection.IN, "SALE", saleId,
                    new BigDecimal("42.00"), "USD", null));
            var p2 = paymentService.createPayment(new CreatePaymentRequest(
                    "pg-idem-1", PaymentMethod.CASH, PaymentDirection.IN, "SALE", saleId,
                    new BigDecimal("42.00"), "USD", null));
            assertThat(p1.status()).isEqualTo(PaymentStatus.COMPLETED);
            assertThat(p2.id()).isEqualTo(p1.id());
        }
    }
}
