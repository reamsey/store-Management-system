package com.storesaas.business;

import com.storesaas.business.branch.domain.BranchRepository;
import com.storesaas.business.business.api.BusinessDtos.BusinessRegistrationResponse;
import com.storesaas.business.business.api.BusinessDtos.RegisterBusinessRequest;
import com.storesaas.business.business.application.BusinessService;
import com.storesaas.business.business.domain.BusinessStatus;
import com.storesaas.business.settings.domain.BusinessSettingsRepository;
import com.storesaas.platform.common.context.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;

class BusinessIntegrationIT extends AbstractIntegrationTest {

    @Autowired
    private BusinessService businessService;

    @Autowired
    private BranchRepository branchRepository;

    @Autowired
    private BusinessSettingsRepository settingsRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void appliesFlywayMigrationsAndIsolatesRegisteredBusinesses() {
        assertThat(postgres.isRunning()).isTrue();
        assertThat(kafka.isRunning()).isTrue();

        BusinessRegistrationResponse first = businessService.register(new RegisterBusinessRequest(
                "Mekong Coffee",
                "TAX-101",
                "USD",
                "Dara",
                "dara@mekongcoffee.kh",
                "+85512333444",
                "Central HQ",
                "HQ",
                "Monivong Blvd"));

        BusinessRegistrationResponse second = businessService.register(new RegisterBusinessRequest(
                "Tonle Sap Bakery",
                "TAX-202",
                "KHR",
                "Bopha",
                "bopha@tonlesap.kh",
                "+85512555666",
                "Bakery HQ",
                "HQ",
                "Riverside"));

        assertThat(first.business().status()).isEqualTo(BusinessStatus.TRIAL);
        assertThat(second.business().businessId()).isNotEqualTo(first.business().businessId());

        transactionTemplate.executeWithoutResult(status -> {
            try (var _ = TenantContext.openScope(second.business().businessId())) {
                assertThat(branchRepository.findById(first.defaultBranch().id())).isEmpty();
                assertThat(branchRepository.existsById(first.defaultBranch().id())).isFalse();
                assertThat(branchRepository.findAll()).hasSize(1);
                assertThat(settingsRepository.findByBusinessId(first.business().businessId())).isEmpty();
                assertThat(settingsRepository.findByBusinessId(second.business().businessId())).isPresent();
            }
        });
    }
}
