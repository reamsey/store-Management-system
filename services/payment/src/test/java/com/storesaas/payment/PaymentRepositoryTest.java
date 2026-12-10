package com.storesaas.payment;

import com.storesaas.payment.payment.domain.Payment;
import com.storesaas.payment.payment.domain.PaymentDirection;
import com.storesaas.payment.payment.domain.PaymentMethod;
import com.storesaas.payment.payment.domain.PaymentRepository;
import com.storesaas.payment.payment.domain.PaymentStatus;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.database.PlatformDatabaseAutoConfiguration;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(PlatformDatabaseAutoConfiguration.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:payment_repo_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false"
})
class PaymentRepositoryTest {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private EntityManager entityManager;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void isolatesPaymentsByBusinessId() {
        UUID biz1PaymentId;
        try (var _ = TenantContext.openScope("biz-pay-1")) {
            Payment p = new Payment();
            p.setIdempotencyKey("k1");
            p.setPaymentNumber("PAY-1");
            p.setMethod(PaymentMethod.CASH);
            p.setStatus(PaymentStatus.COMPLETED);
            p.setDirection(PaymentDirection.IN);
            p.setReferenceType("SALE");
            p.setReferenceId(UUID.randomUUID());
            p.setAmount(new BigDecimal("12.00"));
            biz1PaymentId = paymentRepository.saveAndFlush(p).getId();
        }

        try (var _ = TenantContext.openScope("biz-pay-2")) {
            Payment p2 = new Payment();
            p2.setIdempotencyKey("k1");
            p2.setPaymentNumber("PAY-2");
            p2.setMethod(PaymentMethod.CASH);
            p2.setStatus(PaymentStatus.COMPLETED);
            p2.setDirection(PaymentDirection.IN);
            p2.setReferenceType("SALE");
            p2.setReferenceId(UUID.randomUUID());
            p2.setAmount(new BigDecimal("15.00"));
            paymentRepository.saveAndFlush(p2);

            entityManager.clear();

            assertThat(paymentRepository.findById(biz1PaymentId)).isEmpty();
            assertThat(paymentRepository.existsById(biz1PaymentId)).isFalse();
            assertThat(paymentRepository.findByIdempotencyKey("k1"))
                    .get().extracting(Payment::getPaymentNumber).isEqualTo("PAY-2");
        }
    }
}
