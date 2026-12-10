package com.storesaas.reporting.dashboard.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class ReportDtos {

    private ReportDtos() {
    }

    public record TopProductDto(
            UUID productId,
            BigDecimal qtySold,
            BigDecimal revenueTotal,
            BigDecimal cogsTotal,
            BigDecimal grossProfit) {
    }

    public record DashboardSummaryDto(
            LocalDate fromDate,
            LocalDate toDate,
            int totalSalesCount,
            BigDecimal grossRevenue,
            BigDecimal cogsTotal,
            BigDecimal grossProfit,
            BigDecimal totalPurchaseCost,
            long lowStockItemCount,
            BigDecimal totalStockValuation,
            List<TopProductDto> topProducts) {
    }

    public record SalesReportRowDto(
            UUID id,
            LocalDate reportDate,
            UUID branchId,
            String cashierId,
            String currency,
            int saleCount,
            BigDecimal grossRevenue,
            BigDecimal discountTotal,
            BigDecimal taxTotal,
            BigDecimal cogsTotal,
            BigDecimal grossProfit) {
    }

    public record PurchaseReportRowDto(
            UUID id,
            LocalDate reportDate,
            UUID branchId,
            int receiptCount,
            BigDecimal totalCost) {
    }

    public record StockSnapshotDto(
            UUID id,
            UUID locationId,
            UUID productId,
            UUID variantId,
            BigDecimal onHand,
            BigDecimal available,
            BigDecimal unitCost,
            BigDecimal stockValue,
            boolean lowStock) {
    }

    public record ProfitReportDto(
            LocalDate fromDate,
            LocalDate toDate,
            BigDecimal grossRevenue,
            BigDecimal discountTotal,
            BigDecimal taxTotal,
            BigDecimal cogsTotal,
            BigDecimal grossProfit,
            BigDecimal grossMarginPercent,
            BigDecimal totalPurchaseCost) {
    }

    public record DailyClosingPaymentDto(
            String paymentMethod,
            String currency,
            BigDecimal collectedTotal,
            BigDecimal refundedTotal,
            BigDecimal netTotal) {
    }

    public record DailyClosingReportDto(
            LocalDate reportDate,
            int saleCount,
            BigDecimal grossRevenue,
            BigDecimal cogsTotal,
            BigDecimal grossProfit,
            List<DailyClosingPaymentDto> paymentBreakdown) {
    }
}
