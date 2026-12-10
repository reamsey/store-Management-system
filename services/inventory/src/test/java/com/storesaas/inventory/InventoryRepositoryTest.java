package com.storesaas.inventory;

import com.storesaas.inventory.location.domain.WarehouseLocation;
import com.storesaas.inventory.location.domain.WarehouseLocationRepository;
import com.storesaas.inventory.stock.domain.StockBalance;
import com.storesaas.inventory.stock.domain.StockBalanceRepository;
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
        "spring.datasource.url=jdbc:h2:mem:inventory_repo_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false"
})
class InventoryRepositoryTest {

    @Autowired
    private WarehouseLocationRepository locationRepository;

    @Autowired
    private StockBalanceRepository balanceRepository;

    @Autowired
    private EntityManager entityManager;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void isolatesStockBalancesByBusinessId() {
        UUID biz1BalanceId;
        try (var _ = TenantContext.openScope("biz-inv-1")) {
            WarehouseLocation loc = new WarehouseLocation();
            loc.setBranchId(UUID.randomUUID());
            loc.setCode("MAIN");
            loc.setName("Main Store");
            loc = locationRepository.saveAndFlush(loc);

            StockBalance bal = new StockBalance();
            bal.setLocationId(loc.getId());
            bal.setProductId(UUID.randomUUID());
            bal.increase(new BigDecimal("15"), new BigDecimal("2.00"));
            biz1BalanceId = balanceRepository.saveAndFlush(bal).getId();
        }

        try (var _ = TenantContext.openScope("biz-inv-2")) {
            WarehouseLocation loc2 = new WarehouseLocation();
            loc2.setBranchId(UUID.randomUUID());
            loc2.setCode("MAIN");
            loc2.setName("Main Store Two");
            locationRepository.saveAndFlush(loc2);

            entityManager.clear();

            assertThat(balanceRepository.findById(biz1BalanceId)).isEmpty();
            assertThat(balanceRepository.existsById(biz1BalanceId)).isFalse();
            assertThat(locationRepository.findAll()).extracting(WarehouseLocation::getName).containsExactly("Main Store Two");
        }
    }
}
