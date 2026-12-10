package com.storesaas.purchase;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.database.PlatformDatabaseAutoConfiguration;
import com.storesaas.purchase.order.domain.PurchaseOrder;
import com.storesaas.purchase.order.domain.PurchaseOrderLine;
import com.storesaas.purchase.order.domain.PurchaseOrderRepository;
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
        "spring.datasource.url=jdbc:h2:mem:purchase_repo_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false"
})
class PurchaseRepositoryTest {

    @Autowired
    private PurchaseOrderRepository orderRepository;

    @Autowired
    private EntityManager entityManager;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void isolatesPurchaseOrdersByBusinessId() {
        UUID biz1OrderId;
        try (var _ = TenantContext.openScope("biz-po-1")) {
            PurchaseOrder po = new PurchaseOrder();
            po.setOrderNumber("PO-100");
            po.setSupplierId(UUID.randomUUID());
            po.setBranchId(UUID.randomUUID());
            po.setTotalAmount(new BigDecimal("25.00"));
            PurchaseOrderLine line = new PurchaseOrderLine();
            line.setProductId(UUID.randomUUID());
            line.setQtyOrdered(new BigDecimal("5"));
            line.setUnitCost(new BigDecimal("5.00"));
            line.setLineTotal(new BigDecimal("25.00"));
            po.addLine(line);
            biz1OrderId = orderRepository.saveAndFlush(po).getId();
        }

        try (var _ = TenantContext.openScope("biz-po-2")) {
            PurchaseOrder po2 = new PurchaseOrder();
            po2.setOrderNumber("PO-100");
            po2.setSupplierId(UUID.randomUUID());
            po2.setBranchId(UUID.randomUUID());
            po2.setTotalAmount(new BigDecimal("10.00"));
            orderRepository.saveAndFlush(po2);

            entityManager.clear();

            assertThat(orderRepository.findById(biz1OrderId)).isEmpty();
            assertThat(orderRepository.existsById(biz1OrderId)).isFalse();
            assertThat(orderRepository.findAll()).hasSize(1);
        }
    }
}
