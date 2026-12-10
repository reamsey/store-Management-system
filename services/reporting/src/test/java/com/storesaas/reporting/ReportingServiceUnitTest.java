package com.storesaas.reporting;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.IdempotentEventConsumer;
import com.storesaas.platform.event.ProcessedEventStore;
import com.storesaas.reporting.dashboard.application.ReportingMapper;
import com.storesaas.reporting.dashboard.application.ReportingService;
import com.storesaas.reporting.dashboard.application.ReportingService.SaleLineInput;
import com.storesaas.reporting.dashboard.domain.DailyPaymentSummary;
import com.storesaas.reporting.dashboard.domain.DailyPaymentSummaryRepository;
import com.storesaas.reporting.dashboard.domain.DailyProductSales;
import com.storesaas.reporting.dashboard.domain.DailyProductSalesRepository;
import com.storesaas.reporting.dashboard.domain.DailyPurchaseSummaryRepository;
import com.storesaas.reporting.dashboard.domain.DailySalesSummary;
import com.storesaas.reporting.dashboard.domain.DailySalesSummaryRepository;
import com.storesaas.reporting.dashboard.domain.StockSnapshot;
import com.storesaas.reporting.dashboard.domain.StockSnapshotRepository;
import com.storesaas.reporting.events.infrastructure.ReportingEventListener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportingServiceUnitTest {

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void aggregatesCogsAndGrossProfitCorrectly() {
        DailySalesSummaryRepository salesRepo = mock(DailySalesSummaryRepository.class);
        DailyProductSalesRepository productRepo = mock(DailyProductSalesRepository.class);
        DailyPurchaseSummaryRepository purchaseRepo = mock(DailyPurchaseSummaryRepository.class);
        StockSnapshotRepository stockRepo = mock(StockSnapshotRepository.class);
        DailyPaymentSummaryRepository paymentRepo = mock(DailyPaymentSummaryRepository.class);

        when(salesRepo.findByReportDateAndBranchIdAndCashierIdAndCurrency(any(), any(), any(), any()))
                .thenReturn(Optional.empty());
        when(productRepo.findByReportDateAndProductId(any(), any()))
                .thenReturn(Optional.empty());

        ReportingService service = new ReportingService(
                salesRepo, productRepo, purchaseRepo, stockRepo, paymentRepo,
                Mappers.getMapper(ReportingMapper.class));

        UUID branchId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        LocalDate date = LocalDate.of(2026, 12, 10);

        DailySalesSummary savedSummary = new DailySalesSummary();
        savedSummary.setReportDate(date);
        savedSummary.setBranchId(branchId);
        savedSummary.setCashierId("cashier-1");
        savedSummary.setCurrency("USD");
        savedSummary.addSale(new BigDecimal("100.00"), new BigDecimal("10.00"), BigDecimal.ZERO, new BigDecimal("60.00"));

        DailyPaymentSummary payment = new DailyPaymentSummary();
        payment.setReportDate(date);
        payment.setPaymentMethod("CASH");
        payment.setCurrency("USD");
        payment.addCollection(new BigDecimal("100.00"));

        StockSnapshot lowSnap = new StockSnapshot();
        lowSnap.setLocationId(UUID.randomUUID());
        lowSnap.setProductId(productId);
        lowSnap.setOnHand(new BigDecimal("2.000"));
        lowSnap.setAvailable(new BigDecimal("2.000"));
        lowSnap.setUnitCost(new BigDecimal("15.00"));
        lowSnap.setLowStock(true);

        when(salesRepo.findInRange(date, date, branchId)).thenReturn(List.of(savedSummary));
        when(purchaseRepo.findInRange(date, date, branchId)).thenReturn(List.of());
        when(paymentRepo.findInRange(date, date)).thenReturn(List.of(payment));
        when(stockRepo.findFiltered(false)).thenReturn(List.of(lowSnap));

        try (var _ = TenantContext.openScope("biz-rep-1")) {
            service.applySaleCompleted(
                    branchId,
                    "cashier-1",
                    "USD",
                    new BigDecimal("100.00"),
                    new BigDecimal("10.00"),
                    BigDecimal.ZERO,
                    List.of(new SaleLineInput(productId, new BigDecimal("4"), new BigDecimal("100.00"), new BigDecimal("15.00"))),
                    Instant.parse("2026-12-10T10:00:00Z"));

            var profit = service.getProfitReport(date, date, branchId);
            assertThat(profit.grossRevenue()).isEqualByComparingTo("100.00");
            assertThat(profit.cogsTotal()).isEqualByComparingTo("60.00");
            assertThat(profit.grossProfit()).isEqualByComparingTo("40.00");
            assertThat(profit.grossMarginPercent()).isEqualByComparingTo("40.00");

            var stock = service.getStockReport(false);
            assertThat(stock).hasSize(1);
            assertThat(stock.getFirst().stockValue()).isEqualByComparingTo("30.00");
            assertThat(stock.getFirst().lowStock()).isTrue();
        }
    }

    @Test
    void ignoresDuplicateKafkaEventsViaIdempotentConsumer() throws Exception {
        Set<UUID> seen = new HashSet<>();
        ProcessedEventStore store = (eventId, eventType, processedAt) -> seen.add(eventId);
        IdempotentEventConsumer idempotentConsumer = new IdempotentEventConsumer(store);

        ReportingService service = mock(ReportingService.class);
        ObjectMapper objectMapper = new ObjectMapper();
        ReportingEventListener listener = new ReportingEventListener(objectMapper, idempotentConsumer, service);

        UUID eventId = UUID.randomUUID();
        EventEnvelope<Object> envelope = new EventEnvelope<>(
                eventId,
                "sales.sale-completed.v1",
                1,
                Instant.parse("2026-12-10T10:00:00Z"),
                "biz-rep-dup",
                "corr-1",
                java.util.Map.of(
                        "branchId", UUID.randomUUID().toString(),
                        "cashierId", "cashier-1",
                        "currency", "USD",
                        "totalAmount", 25.00,
                        "discountTotal", 0.00,
                        "taxAmount", 0.00,
                        "lines", List.of(),
                        "occurredAt", "2026-12-10T10:00:00Z"));

        String raw = objectMapper.writeValueAsString(envelope);
        listener.onSalesEvent(raw);
        listener.onSalesEvent(raw);

        verify(service, times(1)).applySaleCompleted(any(), any(), any(), any(), any(), any(), any(), any());
    }
}
