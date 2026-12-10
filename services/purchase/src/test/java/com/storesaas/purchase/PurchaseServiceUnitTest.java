package com.storesaas.purchase;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.purchase.clients.infrastructure.ProcurementReferenceValidator;
import com.storesaas.purchase.common.api.PurchaseDtos.CreateGoodsReceiptRequest;
import com.storesaas.purchase.common.api.PurchaseDtos.CreatePurchaseOrderRequest;
import com.storesaas.purchase.common.api.PurchaseDtos.GoodsReceiptDto;
import com.storesaas.purchase.common.api.PurchaseDtos.OrderLineInput;
import com.storesaas.purchase.common.api.PurchaseDtos.PurchaseOrderDto;
import com.storesaas.purchase.common.api.PurchaseDtos.ReceiptLineInput;
import com.storesaas.purchase.common.application.PurchaseMapper;
import com.storesaas.purchase.common.domain.PurchaseErrorCode;
import com.storesaas.purchase.events.infrastructure.PurchaseEventPublisher;
import com.storesaas.purchase.order.application.PurchaseService;
import com.storesaas.purchase.order.domain.PurchaseOrder;
import com.storesaas.purchase.order.domain.PurchaseOrderRepository;
import com.storesaas.purchase.order.domain.PurchaseOrderStatus;
import com.storesaas.purchase.receipt.domain.GoodsReceipt;
import com.storesaas.purchase.receipt.domain.GoodsReceiptRepository;
import com.storesaas.purchase.returns.domain.PurchaseReturnRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.time.LocalDate;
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

class PurchaseServiceUnitTest {

    private final PurchaseMapper mapper = Mappers.getMapper(PurchaseMapper.class);

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void validatesStateTransitionsAndSupportsPartialThenFullReceiving() {
        PurchaseOrderRepository orderRepository = mock(PurchaseOrderRepository.class);
        GoodsReceiptRepository receiptRepository = mock(GoodsReceiptRepository.class);
        PurchaseReturnRepository returnRepository = mock(PurchaseReturnRepository.class);
        ProcurementReferenceValidator validator = mock(ProcurementReferenceValidator.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<KafkaEventPublisher> publisherProvider = mock(ObjectProvider.class);
        KafkaEventPublisher kafkaPublisher = mock(KafkaEventPublisher.class);
        when(publisherProvider.getIfAvailable()).thenReturn(kafkaPublisher);

        PurchaseEventPublisher eventPublisher = new PurchaseEventPublisher(publisherProvider, "purchase.events");
        PurchaseService service = new PurchaseService(
                orderRepository, receiptRepository, returnRepository, validator, mapper, eventPublisher);

        UUID supplierId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID locationId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        PurchaseOrder[] storedOrder = new PurchaseOrder[1];
        when(orderRepository.save(any(PurchaseOrder.class))).thenAnswer(inv -> {
            PurchaseOrder po = inv.getArgument(0);
            if (po.getId() == null) {
                po.setId(UUID.randomUUID());
            }
            storedOrder[0] = po;
            return po;
        });
        when(orderRepository.findById(any())).thenAnswer(inv -> Optional.ofNullable(storedOrder[0]));
        when(receiptRepository.save(any(GoodsReceipt.class))).thenAnswer(inv -> {
            GoodsReceipt gr = inv.getArgument(0);
            if (gr.getId() == null) {
                gr.setId(UUID.randomUUID());
            }
            return gr;
        });

        try (var _ = TenantContext.openScope("biz-po-u1")) {
            PurchaseOrderDto draft = service.createOrder(new CreatePurchaseOrderRequest(
                    supplierId, branchId, "usd", LocalDate.now().plusDays(3), "Initial stock",
                    List.of(new OrderLineInput(productId, null, new BigDecimal("10"), new BigDecimal("5.50")))));
            assertThat(draft.status()).isEqualTo(PurchaseOrderStatus.DRAFT);
            assertThat(draft.totalAmount()).isEqualByComparingTo("55.00");

            // Cannot receive before approval
            assertThatThrownBy(() -> service.createReceipt(new CreateGoodsReceiptRequest(
                    draft.id(), branchId, locationId, null, true,
                    List.of(new ReceiptLineInput(productId, null, new BigDecimal("4"), new BigDecimal("5.50"))))))
                    .isInstanceOf(BusinessException.class)
                    .extracting(e -> ((BusinessException) e).getErrorCode())
                    .isEqualTo(PurchaseErrorCode.INVALID_STATE_TRANSITION);

            // Approve PO
            PurchaseOrderDto approved = service.approveOrder(draft.id());
            assertThat(approved.status()).isEqualTo(PurchaseOrderStatus.APPROVED);

            // Partial receive 4 of 10
            GoodsReceiptDto partialReceipt = service.createReceipt(new CreateGoodsReceiptRequest(
                    draft.id(), branchId, locationId, "First delivery", true,
                    List.of(new ReceiptLineInput(productId, null, new BigDecimal("4"), new BigDecimal("5.50")))));
            assertThat(partialReceipt.status().name()).isEqualTo("CONFIRMED");
            assertThat(storedOrder[0].getStatus()).isEqualTo(PurchaseOrderStatus.PARTIALLY_RECEIVED);

            // Over-receiving 7 more (> 6 remaining) fails
            assertThatThrownBy(() -> service.createReceipt(new CreateGoodsReceiptRequest(
                    draft.id(), branchId, locationId, "Too much", true,
                    List.of(new ReceiptLineInput(productId, null, new BigDecimal("7"), new BigDecimal("5.50"))))))
                    .isInstanceOf(BusinessException.class)
                    .extracting(e -> ((BusinessException) e).getErrorCode())
                    .isEqualTo(PurchaseErrorCode.OVER_RECEIVING);

            // Receive remaining 6 -> PO becomes RECEIVED
            service.createReceipt(new CreateGoodsReceiptRequest(
                    draft.id(), branchId, locationId, "Final delivery", true,
                    List.of(new ReceiptLineInput(productId, null, new BigDecimal("6"), new BigDecimal("5.50")))));
            assertThat(storedOrder[0].getStatus()).isEqualTo(PurchaseOrderStatus.RECEIVED);

            // Cannot cancel already RECEIVED PO
            assertThatThrownBy(() -> service.cancelOrder(draft.id()))
                    .isInstanceOf(BusinessException.class)
                    .extracting(e -> ((BusinessException) e).getErrorCode())
                    .isEqualTo(PurchaseErrorCode.INVALID_STATE_TRANSITION);

            verify(kafkaPublisher, times(2)).publish(eq("purchase.events"), any());
        }
    }
}
