package com.storesaas.sales;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.sales.clients.infrastructure.SalesIntegrationGateway;
import com.storesaas.sales.clients.infrastructure.SalesIntegrationGateway.ResolvedPricing;
import com.storesaas.sales.common.api.SalesDtos.CloseShiftRequest;
import com.storesaas.sales.common.api.SalesDtos.CreateSaleOrderRequest;
import com.storesaas.sales.common.api.SalesDtos.CreateSalesReturnRequest;
import com.storesaas.sales.common.api.SalesDtos.OpenShiftRequest;
import com.storesaas.sales.common.api.SalesDtos.ReturnLineInput;
import com.storesaas.sales.common.api.SalesDtos.SaleLineInput;
import com.storesaas.sales.common.api.SalesDtos.SaleOrderDto;
import com.storesaas.sales.common.api.SalesDtos.ShiftDto;
import com.storesaas.sales.common.application.SalesMapper;
import com.storesaas.sales.common.domain.SalesErrorCode;
import com.storesaas.sales.events.infrastructure.SalesEventPublisher;
import com.storesaas.sales.order.application.SalesService;
import com.storesaas.sales.order.domain.SaleOrder;
import com.storesaas.sales.order.domain.SaleOrderRepository;
import com.storesaas.sales.order.domain.SaleOrderStatus;
import com.storesaas.sales.receipt.domain.ReceiptRepository;
import com.storesaas.sales.receipt.domain.ReceiptSequence;
import com.storesaas.sales.receipt.domain.ReceiptSequenceRepository;
import com.storesaas.sales.returns.domain.SalesReturn;
import com.storesaas.sales.returns.domain.SalesReturnRepository;
import com.storesaas.sales.shift.domain.CashierShift;
import com.storesaas.sales.shift.domain.CashierShiftRepository;
import com.storesaas.sales.shift.domain.ShiftStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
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

class SalesServiceUnitTest {

    private final SalesMapper mapper = Mappers.getMapper(SalesMapper.class);

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void enforcesOpenShiftCreatesPendingPaymentSaleAndCompletesWithGaplessReceipt() {
        CashierShiftRepository shiftRepo = mock(CashierShiftRepository.class);
        SaleOrderRepository orderRepo = mock(SaleOrderRepository.class);
        ReceiptSequenceRepository seqRepo = mock(ReceiptSequenceRepository.class);
        ReceiptRepository receiptRepo = mock(ReceiptRepository.class);
        SalesReturnRepository returnRepo = mock(SalesReturnRepository.class);
        SalesIntegrationGateway gateway = mock(SalesIntegrationGateway.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<KafkaEventPublisher> publisherProvider = mock(ObjectProvider.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<SalesIntegrationGateway> gatewayProvider = mock(ObjectProvider.class);
        KafkaEventPublisher kafkaPublisher = mock(KafkaEventPublisher.class);
        when(publisherProvider.getIfAvailable()).thenReturn(kafkaPublisher);
        when(gatewayProvider.getIfAvailable()).thenReturn(gateway);

        SalesEventPublisher eventPublisher = new SalesEventPublisher(publisherProvider, gatewayProvider, "sales.events");
        SalesService service = new SalesService(
                shiftRepo, orderRepo, seqRepo, receiptRepo, returnRepo, gateway, mapper, eventPublisher);

        UUID branchId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        CashierShift[] activeShift = new CashierShift[1];
        when(shiftRepo.findFirstByBranchIdAndCashierUserIdAndStatus(eq(branchId), any(), eq(ShiftStatus.OPEN)))
                .thenAnswer(inv -> Optional.ofNullable(activeShift[0]));
        when(shiftRepo.save(any(CashierShift.class))).thenAnswer(inv -> {
            CashierShift s = inv.getArgument(0);
            if (s.getId() == null) {
                s.setId(UUID.randomUUID());
            }
            activeShift[0] = s;
            return s;
        });
        when(shiftRepo.findById(any())).thenAnswer(inv -> Optional.ofNullable(activeShift[0]));

        SaleOrder[] storedOrder = new SaleOrder[1];
        when(orderRepo.saveAndFlush(any(SaleOrder.class))).thenAnswer(inv -> {
            SaleOrder o = inv.getArgument(0);
            o.setId(UUID.randomUUID());
            storedOrder[0] = o;
            return o;
        });
        when(orderRepo.save(any(SaleOrder.class))).thenAnswer(inv -> {
            SaleOrder o = inv.getArgument(0);
            storedOrder[0] = o;
            return o;
        });
        when(orderRepo.findById(any())).thenAnswer(inv -> Optional.ofNullable(storedOrder[0]));

        ReceiptSequence seq = new ReceiptSequence();
        seq.setBusinessId("biz-sale-u1");
        seq.setBranchId(branchId);
        seq.setLastSequence(0);
        when(seqRepo.findByBranchIdForUpdate(branchId)).thenReturn(Optional.of(seq));
        when(returnRepo.save(any(SalesReturn.class))).thenAnswer(inv -> {
            SalesReturn r = inv.getArgument(0);
            r.setId(UUID.randomUUID());
            return r;
        });

        try (var _ = TenantContext.openScope("biz-sale-u1")) {
            // 1. Fails without open shift
            assertThatThrownBy(() -> service.createSaleOrder(new CreateSaleOrderRequest(
                    branchId, null, null, "USD", BigDecimal.ZERO, BigDecimal.ZERO, "CASH",
                    List.of(new SaleLineInput(productId, null, BigDecimal.TWO, null, null, null, null)))))
                    .isInstanceOf(BusinessException.class)
                    .extracting(e -> ((BusinessException) e).getErrorCode())
                    .isEqualTo(SalesErrorCode.SHIFT_REQUIRED);

            // 2. Open shift -> checkout creates PENDING_PAYMENT sale
            ShiftDto shift = service.openShift(new OpenShiftRequest(branchId, new BigDecimal("100.00"), "USD"));
            when(gateway.resolveProductPricing(eq(productId), any(), eq("USD"), any(), any(), any()))
                    .thenReturn(new ResolvedPricing("Iced Coffee", new BigDecimal("3.50"), new BigDecimal("1.50")));
            UUID paymentId = UUID.randomUUID();
            when(gateway.initiatePayment(any(), eq("CASH"), eq(new BigDecimal("7.00")), eq("USD")))
                    .thenReturn(paymentId);

            SaleOrderDto pending = service.createSaleOrder(new CreateSaleOrderRequest(
                    branchId, null, null, "USD", BigDecimal.ZERO, BigDecimal.ZERO, "CASH",
                    List.of(new SaleLineInput(productId, null, BigDecimal.TWO, null, null, null, null))));
            assertThat(pending.status()).isEqualTo(SaleOrderStatus.PENDING_PAYMENT);
            assertThat(pending.totalAmount()).isEqualByComparingTo("7.00");

            // 3. Payment completed event marks sale COMPLETED, issues receipt & updates cash drawer
            SaleOrderDto completed = service.completeSaleFromPayment(pending.id(), paymentId);
            assertThat(completed.status()).isEqualTo(SaleOrderStatus.COMPLETED);
            assertThat(completed.receiptNumber()).endsWith("-000001");
            assertThat(activeShift[0].getExpectedCash()).isEqualByComparingTo("107.00");

            // 4. Close shift calculates variance
            ShiftDto closed = service.closeShift(shift.id(), new CloseShiftRequest(new BigDecimal("106.50")));
            assertThat(closed.varianceAmount()).isEqualByComparingTo("-0.50");

            // 5. Return publishes sales.return-created.v1
            var ret = service.createSalesReturn(new CreateSalesReturnRequest(
                    completed.id(), null, "Wrong flavor",
                    List.of(new ReturnLineInput(productId, null, BigDecimal.ONE))));
            assertThat(ret.refundTotal()).isEqualByComparingTo("3.50");
            verify(kafkaPublisher, times(2)).publish(eq("sales.events"), any());
        }
    }
}
