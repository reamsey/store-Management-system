package com.storesaas.reporting;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.database.PlatformDatabaseAutoConfiguration;
import com.storesaas.reporting.dashboard.domain.DailySalesSummary;
import com.storesaas.reporting.dashboard.domain.DailySalesSummaryRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(PlatformDatabaseAutoConfiguration.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:reporting_repo_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false"
})
class ReportingRepositoryTest {

    @Autowired
    private DailySalesSummaryRepository salesRepository;

    @Autowired
    private EntityManager entityManager;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void isolatesReportSummariesByBusinessId() {
        LocalDate date = LocalDate.of(2026, 12, 10);
        try (var _ = TenantContext.openScope("biz-rep-tenant-1")) {
            DailySalesSummary s1 = new DailySalesSummary();
            s1.setReportDate(date);
            s1.setBranchId(UUID.randomUUID());
            s1.setCashierId("cashier-a");
            s1.setCurrency("USD");
            s1.addSale(new BigDecimal("50.00"), BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("25.00"));
            salesRepository.saveAndFlush(s1);
        }

        try (var _ = TenantContext.openScope("biz-rep-tenant-2")) {
            DailySalesSummary s2 = new DailySalesSummary();
            s2.setReportDate(date);
            s2.setBranchId(UUID.randomUUID());
            s2.setCashierId("cashier-b");
            s2.setCurrency("USD");
            s2.addSale(new BigDecimal("120.00"), BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("70.00"));
            salesRepository.saveAndFlush(s2);

            entityManager.clear();

            assertThat(salesRepository.findInRange(date, date, null))
                    .extracting(DailySalesSummary::getCashierId)
                    .containsExactly("cashier-b");
        }
    }
}
