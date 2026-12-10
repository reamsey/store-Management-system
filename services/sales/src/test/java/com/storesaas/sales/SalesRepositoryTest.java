package com.storesaas.sales;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.database.PlatformDatabaseAutoConfiguration;
import com.storesaas.sales.shift.domain.CashierShift;
import com.storesaas.sales.shift.domain.CashierShiftRepository;
import com.storesaas.sales.shift.domain.ShiftStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(PlatformDatabaseAutoConfiguration.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:sales_repo_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false"
})
class SalesRepositoryTest {

    @Autowired
    private CashierShiftRepository shiftRepository;

    @Autowired
    private EntityManager entityManager;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void isolatesShiftsByBusinessId() {
        UUID biz1ShiftId;
        try (var _ = TenantContext.openScope("biz-sale-1")) {
            CashierShift shift = new CashierShift();
            shift.setBranchId(UUID.randomUUID());
            shift.setCashierUserId("cashier-1");
            shift.setStatus(ShiftStatus.OPEN);
            shift.setOpeningCash(new BigDecimal("50.00"));
            shift.setExpectedCash(new BigDecimal("50.00"));
            shift.setOpenedAt(Instant.now());
            biz1ShiftId = shiftRepository.saveAndFlush(shift).getId();
        }

        try (var _ = TenantContext.openScope("biz-sale-2")) {
            CashierShift shift2 = new CashierShift();
            shift2.setBranchId(UUID.randomUUID());
            shift2.setCashierUserId("cashier-2");
            shift2.setStatus(ShiftStatus.OPEN);
            shift2.setOpeningCash(new BigDecimal("75.00"));
            shift2.setExpectedCash(new BigDecimal("75.00"));
            shift2.setOpenedAt(Instant.now());
            shiftRepository.saveAndFlush(shift2);

            entityManager.clear();

            assertThat(shiftRepository.findById(biz1ShiftId)).isEmpty();
            assertThat(shiftRepository.findAll()).extracting(CashierShift::getCashierUserId).containsExactly("cashier-2");
        }
    }
}
