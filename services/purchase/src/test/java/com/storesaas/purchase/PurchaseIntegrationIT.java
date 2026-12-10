package com.storesaas.purchase;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.purchase.common.api.PurchaseDtos.CreateGoodsReceiptRequest;
import com.storesaas.purchase.common.api.PurchaseDtos.CreatePurchaseOrderRequest;
import com.storesaas.purchase.common.api.PurchaseDtos.OrderLineInput;
import com.storesaas.purchase.common.api.PurchaseDtos.ReceiptLineInput;
import com.storesaas.purchase.order.application.PurchaseService;
import com.storesaas.purchase.order.domain.PurchaseOrderStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PurchaseIntegrationIT extends AbstractIntegrationTest {

    @Autowired
    private PurchaseService purchaseService;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void runsFlywayMigrationsAndCompletesPurchaseOrderReceivingLifecycle() {
        assertThat(postgres.isRunning()).isTrue();
        assertThat(kafka.isRunning()).isTrue();

        UUID productId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID locationId = UUID.randomUUID();

        try (var _ = TenantContext.openScope("biz-po-pg-1")) {
            var po = purchaseService.createOrder(new CreatePurchaseOrderRequest(
                    UUID.randomUUID(), branchId, "USD", null, "PG IT",
                    List.of(new OrderLineInput(productId, null, new BigDecimal("12"), new BigDecimal("2.50")))));
            purchaseService.approveOrder(po.id());
            purchaseService.createReceipt(new CreateGoodsReceiptRequest(
                    po.id(), branchId, locationId, "Full receipt", true,
                    List.of(new ReceiptLineInput(productId, null, new BigDecimal("12"), new BigDecimal("2.50")))));
            assertThat(purchaseService.getOrder(po.id()).status()).isEqualTo(PurchaseOrderStatus.RECEIVED);
        }
    }
}
