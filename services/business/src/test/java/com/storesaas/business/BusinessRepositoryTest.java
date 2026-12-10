package com.storesaas.business;

import com.storesaas.business.branch.domain.Branch;
import com.storesaas.business.branch.domain.BranchRepository;
import com.storesaas.business.business.domain.Business;
import com.storesaas.business.business.domain.BusinessRepository;
import com.storesaas.business.business.domain.BusinessStatus;
import com.storesaas.business.settings.domain.BusinessSettings;
import com.storesaas.business.settings.domain.BusinessSettingsRepository;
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
        "spring.datasource.url=jdbc:h2:mem:business_repo_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false"
})
class BusinessRepositoryTest {

    @Autowired
    private BusinessRepository businessRepository;

    @Autowired
    private BranchRepository branchRepository;

    @Autowired
    private BusinessSettingsRepository settingsRepository;

    @Autowired
    private EntityManager entityManager;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void isolatesBranchesAndSettingsByBusinessIdWhileAllowingAdminBusinessLookup() {
        Business b1 = new Business();
        b1.setBusinessId("biz-h2-1");
        b1.setName("Alpha Store");
        b1.setDefaultCurrency("USD");
        b1.setStatus(BusinessStatus.TRIAL);
        b1.setOwnerName("Owner One");
        b1.setOwnerEmail("owner1@alpha.kh");
        businessRepository.saveAndFlush(b1);

        Business b2 = new Business();
        b2.setBusinessId("biz-h2-2");
        b2.setName("Beta Store");
        b2.setDefaultCurrency("KHR");
        b2.setStatus(BusinessStatus.ACTIVE);
        b2.setOwnerName("Owner Two");
        b2.setOwnerEmail("owner2@beta.kh");
        businessRepository.saveAndFlush(b2);

        UUID biz1BranchId;
        try (var _ = TenantContext.openScope("biz-h2-1")) {
            Branch branch = new Branch();
            branch.setCode("HQ");
            branch.setName("Alpha HQ");
            branch.setHeadquarters(true);
            biz1BranchId = branchRepository.saveAndFlush(branch).getId();

            BusinessSettings settings = new BusinessSettings();
            settings.setTaxRate(new BigDecimal("0.1000"));
            settings.setLowStockDefaultThreshold(5);
            settingsRepository.saveAndFlush(settings);
        }

        try (var _ = TenantContext.openScope("biz-h2-2")) {
            Branch branch2 = new Branch();
            branch2.setCode("HQ");
            branch2.setName("Beta HQ");
            branch2.setHeadquarters(true);
            branchRepository.saveAndFlush(branch2);

            entityManager.clear();
            assertThat(branchRepository.findById(biz1BranchId)).isEmpty();
            assertThat(branchRepository.existsById(biz1BranchId)).isFalse();
            assertThat(branchRepository.findAll()).extracting(Branch::getName).containsExactly("Beta HQ");
            assertThat(settingsRepository.findByBusinessId("biz-h2-1")).isEmpty();
            assertThat(businessRepository.findAll()).hasSize(2);
        }
    }
}
