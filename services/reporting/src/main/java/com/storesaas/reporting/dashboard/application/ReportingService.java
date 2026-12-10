package com.storesaas.reporting.dashboard.application;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.reporting.common.infrastructure.CacheConfig;
import com.storesaas.reporting.dashboard.api.ReportDtos.DailyClosingPaymentDto;
import com.storesaas.reporting.dashboard.api.ReportDtos.DailyClosingReportDto;
import com.storesaas.reporting.dashboard.api.ReportDtos.DashboardSummaryDto;
import com.storesaas.reporting.dashboard.api.ReportDtos.ProfitReportDto;
import com.storesaas.reporting.dashboard.api.ReportDtos.PurchaseReportRowDto;
import com.storesaas.reporting.dashboard.api.ReportDtos.SalesReportRowDto;
import com.storesaas.reporting.dashboard.api.ReportDtos.StockSnapshotDto;
import com.storesaas.reporting.dashboard.api.ReportDtos.TopProductDto;
import com.storesaas.reporting.dashboard.domain.DailyPaymentSummary;
import com.storesaas.reporting.dashboard.domain.DailyPaymentSummaryRepository;
import com.storesaas.reporting.dashboard.domain.DailyProductSales;
import com.storesaas.reporting.dashboard.domain.DailyProductSalesRepository;
import com.storesaas.reporting.dashboard.domain.DailyPurchaseSummary;
import com.storesaas.reporting.dashboard.domain.DailyPurchaseSummaryRepository;
import com.storesaas.reporting.dashboard.domain.DailySalesSummary;
import com.storesaas.reporting.dashboard.domain.DailySalesSummaryRepository;
import com.storesaas.reporting.dashboard.domain.StockSnapshot;
import com.storesaas.reporting.dashboard.domain.StockSnapshotRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ReportingService {

    public record SaleLineInput(UUID productId, BigDecimal qty, BigDecimal lineTotal, BigDecimal unitCost) {
    }

    public record PurchaseLineInput(UUID productId, BigDecimal qty, BigDecimal unitCost) {
    }

    private static final UUID DEFAULT_BRANCH_ID = UUID.fromString("00000000-0000-0000-0000-000000000000");

    private final DailySalesSummaryRepository salesRepository;
    private final DailyProductSalesRepository productSalesRepository;
    private final DailyPurchaseSummaryRepository purchaseRepository;
    private final StockSnapshotRepository stockSnapshotRepository;
    private final DailyPaymentSummaryRepository paymentSummaryRepository;
    private final ReportingMapper mapper;

    public ReportingService(
            DailySalesSummaryRepository salesRepository,
            DailyProductSalesRepository productSalesRepository,
            DailyPurchaseSummaryRepository purchaseRepository,
            StockSnapshotRepository stockSnapshotRepository,
            DailyPaymentSummaryRepository paymentSummaryRepository,
            ReportingMapper mapper) {
        this.salesRepository = salesRepository;
        this.productSalesRepository = productSalesRepository;
        this.purchaseRepository = purchaseRepository;
        this.stockSnapshotRepository = stockSnapshotRepository;
        this.paymentSummaryRepository = paymentSummaryRepository;
        this.mapper = mapper;
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.DASHBOARD_CACHE, allEntries = true)
    public void applySaleCompleted(
            UUID branchId,
            String cashierId,
            String currency,
            BigDecimal totalAmount,
            BigDecimal discountTotal,
            BigDecimal taxAmount,
            List<SaleLineInput> lines,
            Instant occurredAt) {
        String businessId = TenantContext.requireBusinessId();
        LocalDate date = toUtcDate(occurredAt);
        UUID safeBranchId = branchId != null ? branchId : DEFAULT_BRANCH_ID;
        String safeCashier = cashierId != null && !cashierId.isBlank() ? cashierId : "system";
        String safeCurrency = normalizeCurrency(currency);

        BigDecimal totalCogs = BigDecimal.ZERO;
        for (SaleLineInput line : lines) {
            BigDecimal qty = zeroIfNull(line.qty());
            BigDecimal unitCost = zeroIfNull(line.unitCost());
            BigDecimal lineCogs = qty.multiply(unitCost).setScale(2, RoundingMode.HALF_UP);
            totalCogs = totalCogs.add(lineCogs);

            if (line.productId() != null) {
                DailyProductSales prodSales = productSalesRepository
                        .findByReportDateAndProductId(date, line.productId())
                        .orElseGet(() -> {
                            DailyProductSales created = new DailyProductSales();
                            created.setBusinessId(businessId);
                            created.setReportDate(date);
                            created.setProductId(line.productId());
                            return created;
                        });
                prodSales.addLine(qty, zeroIfNull(line.lineTotal()), lineCogs);
                productSalesRepository.save(prodSales);
            }
        }

        DailySalesSummary summary = salesRepository
                .findByReportDateAndBranchIdAndCashierIdAndCurrency(date, safeBranchId, safeCashier, safeCurrency)
                .orElseGet(() -> {
                    DailySalesSummary created = new DailySalesSummary();
                    created.setBusinessId(businessId);
                    created.setReportDate(date);
                    created.setBranchId(safeBranchId);
                    created.setCashierId(safeCashier);
                    created.setCurrency(safeCurrency);
                    return created;
                });
        summary.addSale(
                zeroIfNull(totalAmount),
                zeroIfNull(discountTotal),
                zeroIfNull(taxAmount),
                totalCogs);
        salesRepository.save(summary);
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.DASHBOARD_CACHE, allEntries = true)
    public void applySaleReturn(
            UUID branchId,
            String currency,
            BigDecimal refundTotal,
            List<SaleLineInput> lines,
            Instant occurredAt) {
        String businessId = TenantContext.requireBusinessId();
        LocalDate date = toUtcDate(occurredAt);
        UUID safeBranchId = branchId != null ? branchId : DEFAULT_BRANCH_ID;
        String safeCurrency = normalizeCurrency(currency);

        BigDecimal totalCogsReversed = BigDecimal.ZERO;
        for (SaleLineInput line : lines) {
            BigDecimal qty = zeroIfNull(line.qty());
            BigDecimal lineCogs = qty.multiply(zeroIfNull(line.unitCost())).setScale(2, RoundingMode.HALF_UP);
            totalCogsReversed = totalCogsReversed.add(lineCogs);

            if (line.productId() != null) {
                productSalesRepository.findByReportDateAndProductId(date, line.productId())
                        .ifPresent(prod -> {
                            prod.subtractLine(qty, zeroIfNull(line.lineTotal()), lineCogs);
                            productSalesRepository.save(prod);
                        });
            }
        }

        DailySalesSummary summary = salesRepository
                .findByReportDateAndBranchIdAndCashierIdAndCurrency(date, safeBranchId, "returns", safeCurrency)
                .orElseGet(() -> {
                    DailySalesSummary created = new DailySalesSummary();
                    created.setBusinessId(businessId);
                    created.setReportDate(date);
                    created.setBranchId(safeBranchId);
                    created.setCashierId("returns");
                    created.setCurrency(safeCurrency);
                    return created;
                });
        summary.subtractReturn(zeroIfNull(refundTotal), totalCogsReversed);
        salesRepository.save(summary);
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.DASHBOARD_CACHE, allEntries = true)
    public void applyPurchaseReceipt(UUID branchId, List<PurchaseLineInput> lines, Instant occurredAt) {
        String businessId = TenantContext.requireBusinessId();
        LocalDate date = toUtcDate(occurredAt);
        UUID safeBranchId = branchId != null ? branchId : DEFAULT_BRANCH_ID;
        BigDecimal totalCost = lines.stream()
                .map(line -> zeroIfNull(line.qty()).multiply(zeroIfNull(line.unitCost())).setScale(2, RoundingMode.HALF_UP))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        DailyPurchaseSummary summary = purchaseRepository
                .findByReportDateAndBranchId(date, safeBranchId)
                .orElseGet(() -> {
                    DailyPurchaseSummary created = new DailyPurchaseSummary();
                    created.setBusinessId(businessId);
                    created.setReportDate(date);
                    created.setBranchId(safeBranchId);
                    return created;
                });
        summary.addReceipt(totalCost);
        purchaseRepository.save(summary);
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.DASHBOARD_CACHE, allEntries = true)
    public void applyPurchaseReturn(UUID branchId, List<PurchaseLineInput> lines, Instant occurredAt) {
        String businessId = TenantContext.requireBusinessId();
        LocalDate date = toUtcDate(occurredAt);
        UUID safeBranchId = branchId != null ? branchId : DEFAULT_BRANCH_ID;
        BigDecimal totalCost = lines.stream()
                .map(line -> zeroIfNull(line.qty()).multiply(zeroIfNull(line.unitCost())).setScale(2, RoundingMode.HALF_UP))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        DailyPurchaseSummary summary = purchaseRepository
                .findByReportDateAndBranchId(date, safeBranchId)
                .orElseGet(() -> {
                    DailyPurchaseSummary created = new DailyPurchaseSummary();
                    created.setBusinessId(businessId);
                    created.setReportDate(date);
                    created.setBranchId(safeBranchId);
                    return created;
                });
        summary.subtractReturn(totalCost);
        purchaseRepository.save(summary);
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.DASHBOARD_CACHE, allEntries = true)
    public void applyStockChanged(
            UUID locationId,
            UUID productId,
            UUID variantId,
            BigDecimal unitCost,
            BigDecimal onHand,
            BigDecimal available) {
        if (locationId == null || productId == null) {
            return;
        }
        String businessId = TenantContext.requireBusinessId();
        StockSnapshot snapshot = stockSnapshotRepository
                .findKey(locationId, productId, variantId)
                .orElseGet(() -> {
                    StockSnapshot created = new StockSnapshot();
                    created.setBusinessId(businessId);
                    created.setLocationId(locationId);
                    created.setProductId(productId);
                    created.setVariantId(variantId);
                    return created;
                });
        snapshot.setOnHand(zeroIfNull(onHand));
        snapshot.setAvailable(zeroIfNull(available));
        if (unitCost != null) {
            snapshot.setUnitCost(unitCost);
        }
        if (snapshot.getAvailable().compareTo(BigDecimal.valueOf(5)) > 0) {
            snapshot.setLowStock(false);
        }
        stockSnapshotRepository.save(snapshot);
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.DASHBOARD_CACHE, allEntries = true)
    public void applyStockLow(UUID locationId, UUID productId, UUID variantId, BigDecimal available) {
        if (locationId == null || productId == null) {
            return;
        }
        String businessId = TenantContext.requireBusinessId();
        StockSnapshot snapshot = stockSnapshotRepository
                .findKey(locationId, productId, variantId)
                .orElseGet(() -> {
                    StockSnapshot created = new StockSnapshot();
                    created.setBusinessId(businessId);
                    created.setLocationId(locationId);
                    created.setProductId(productId);
                    created.setVariantId(variantId);
                    return created;
                });
        if (available != null) {
            snapshot.setAvailable(available);
        }
        snapshot.setLowStock(true);
        stockSnapshotRepository.save(snapshot);
    }

    @Transactional
    public void applyPaymentCompleted(String method, String currency, BigDecimal amount, Instant occurredAt) {
        String businessId = TenantContext.requireBusinessId();
        LocalDate date = toUtcDate(occurredAt);
        String safeMethod = method != null ? method : "CASH";
        String safeCurrency = normalizeCurrency(currency);
        DailyPaymentSummary summary = paymentSummaryRepository
                .findByReportDateAndPaymentMethodAndCurrency(date, safeMethod, safeCurrency)
                .orElseGet(() -> {
                    DailyPaymentSummary created = new DailyPaymentSummary();
                    created.setBusinessId(businessId);
                    created.setReportDate(date);
                    created.setPaymentMethod(safeMethod);
                    created.setCurrency(safeCurrency);
                    return created;
                });
        summary.addCollection(zeroIfNull(amount));
        paymentSummaryRepository.save(summary);
    }

    @Transactional
    public void applyPaymentRefund(String currency, BigDecimal refundAmount, Instant occurredAt) {
        String businessId = TenantContext.requireBusinessId();
        LocalDate date = toUtcDate(occurredAt);
        String safeCurrency = normalizeCurrency(currency);
        DailyPaymentSummary summary = paymentSummaryRepository
                .findByReportDateAndPaymentMethodAndCurrency(date, "REFUND", safeCurrency)
                .orElseGet(() -> {
                    DailyPaymentSummary created = new DailyPaymentSummary();
                    created.setBusinessId(businessId);
                    created.setReportDate(date);
                    created.setPaymentMethod("REFUND");
                    created.setCurrency(safeCurrency);
                    return created;
                });
        summary.addRefund(zeroIfNull(refundAmount));
        paymentSummaryRepository.save(summary);
    }

    @Transactional(readOnly = true)
    @Cacheable(
            cacheNames = CacheConfig.DASHBOARD_CACHE,
            key = "T(com.storesaas.platform.common.context.TenantContext).requireBusinessId() + ':' + (#fromDate ?: '') + ':' + (#toDate ?: '') + ':' + (#branchId ?: '')")
    public DashboardSummaryDto getDashboard(LocalDate fromDate, LocalDate toDate, UUID branchId) {
        LocalDate start = fromDate != null ? fromDate : LocalDate.now(ZoneOffset.UTC).minusDays(30);
        LocalDate end = toDate != null ? toDate : LocalDate.now(ZoneOffset.UTC);

        List<DailySalesSummary> sales = salesRepository.findInRange(start, end, branchId);
        int totalSales = sales.stream().mapToInt(DailySalesSummary::getSaleCount).sum();
        BigDecimal revenue = sales.stream().map(DailySalesSummary::getGrossRevenue).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal cogs = sales.stream().map(DailySalesSummary::getCogsTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal profit = revenue.subtract(cogs);

        BigDecimal purchaseCost = purchaseRepository.findInRange(start, end, branchId).stream()
                .map(DailyPurchaseSummary::getTotalCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<StockSnapshot> snapshots = stockSnapshotRepository.findFiltered(false);
        long lowStockCount = snapshots.stream().filter(StockSnapshot::isLowStock).count();
        BigDecimal stockValuation = snapshots.stream()
                .map(s -> s.getOnHand().multiply(s.getUnitCost()).setScale(2, RoundingMode.HALF_UP))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<UUID, TopProductAccumulator> byProduct = productSalesRepository.findInRange(start, end).stream()
                .collect(Collectors.toMap(
                        DailyProductSales::getProductId,
                        p -> new TopProductAccumulator(p.getQtySold(), p.getRevenueTotal(), p.getCogsTotal()),
                        TopProductAccumulator::merge));

        List<TopProductDto> topProducts = byProduct.entrySet().stream()
                .map(e -> new TopProductDto(
                        e.getKey(),
                        e.getValue().qty(),
                        e.getValue().revenue(),
                        e.getValue().cogs(),
                        e.getValue().revenue().subtract(e.getValue().cogs())))
                .sorted(Comparator.comparing(TopProductDto::revenueTotal).reversed())
                .limit(10)
                .toList();

        return new DashboardSummaryDto(
                start,
                end,
                totalSales,
                revenue,
                cogs,
                profit,
                purchaseCost,
                lowStockCount,
                stockValuation,
                topProducts);
    }

    @Transactional(readOnly = true)
    public List<SalesReportRowDto> getSalesReport(LocalDate fromDate, LocalDate toDate, UUID branchId) {
        LocalDate start = fromDate != null ? fromDate : LocalDate.now(ZoneOffset.UTC).minusDays(30);
        LocalDate end = toDate != null ? toDate : LocalDate.now(ZoneOffset.UTC);
        return salesRepository.findInRange(start, end, branchId).stream()
                .map(mapper::toSalesRowDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public String exportSalesCsv(LocalDate fromDate, LocalDate toDate, UUID branchId) {
        List<SalesReportRowDto> rows = getSalesReport(fromDate, toDate, branchId);
        StringBuilder sb = new StringBuilder("reportDate,branchId,cashierId,currency,saleCount,grossRevenue,discountTotal,taxTotal,cogsTotal,grossProfit\n");
        for (SalesReportRowDto row : rows) {
            sb.append(row.reportDate()).append(',')
                    .append(row.branchId()).append(',')
                    .append(csvEscape(row.cashierId())).append(',')
                    .append(row.currency()).append(',')
                    .append(row.saleCount()).append(',')
                    .append(row.grossRevenue()).append(',')
                    .append(row.discountTotal()).append(',')
                    .append(row.taxTotal()).append(',')
                    .append(row.cogsTotal()).append(',')
                    .append(row.grossProfit()).append('\n');
        }
        return sb.toString();
    }

    @Transactional(readOnly = true)
    public List<PurchaseReportRowDto> getPurchasesReport(LocalDate fromDate, LocalDate toDate, UUID branchId) {
        LocalDate start = fromDate != null ? fromDate : LocalDate.now(ZoneOffset.UTC).minusDays(30);
        LocalDate end = toDate != null ? toDate : LocalDate.now(ZoneOffset.UTC);
        return purchaseRepository.findInRange(start, end, branchId).stream()
                .map(mapper::toPurchaseRowDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StockSnapshotDto> getStockReport(boolean lowStockOnly) {
        return stockSnapshotRepository.findFiltered(lowStockOnly).stream()
                .map(mapper::toStockSnapshotDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProfitReportDto getProfitReport(LocalDate fromDate, LocalDate toDate, UUID branchId) {
        LocalDate start = fromDate != null ? fromDate : LocalDate.now(ZoneOffset.UTC).minusDays(30);
        LocalDate end = toDate != null ? toDate : LocalDate.now(ZoneOffset.UTC);

        List<DailySalesSummary> sales = salesRepository.findInRange(start, end, branchId);
        BigDecimal grossRevenue = sales.stream().map(DailySalesSummary::getGrossRevenue).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal discountTotal = sales.stream().map(DailySalesSummary::getDiscountTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal taxTotal = sales.stream().map(DailySalesSummary::getTaxTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal cogsTotal = sales.stream().map(DailySalesSummary::getCogsTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal grossProfit = grossRevenue.subtract(cogsTotal);
        BigDecimal marginPct = grossRevenue.compareTo(BigDecimal.ZERO) > 0
                ? grossProfit.multiply(BigDecimal.valueOf(100)).divide(grossRevenue, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal purchaseCost = purchaseRepository.findInRange(start, end, branchId).stream()
                .map(DailyPurchaseSummary::getTotalCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new ProfitReportDto(start, end, grossRevenue, discountTotal, taxTotal, cogsTotal, grossProfit, marginPct, purchaseCost);
    }

    @Transactional(readOnly = true)
    public DailyClosingReportDto getDailyClosingReport(LocalDate reportDate) {
        LocalDate date = reportDate != null ? reportDate : LocalDate.now(ZoneOffset.UTC);
        List<DailySalesSummary> sales = salesRepository.findInRange(date, date, null);
        int saleCount = sales.stream().mapToInt(DailySalesSummary::getSaleCount).sum();
        BigDecimal grossRevenue = sales.stream().map(DailySalesSummary::getGrossRevenue).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal cogsTotal = sales.stream().map(DailySalesSummary::getCogsTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal grossProfit = grossRevenue.subtract(cogsTotal);

        List<DailyClosingPaymentDto> payments = paymentSummaryRepository.findInRange(date, date).stream()
                .map(mapper::toClosingPaymentDto)
                .toList();

        return new DailyClosingReportDto(date, saleCount, grossRevenue, cogsTotal, grossProfit, payments);
    }

    private LocalDate toUtcDate(Instant instant) {
        return (instant != null ? instant : Instant.now()).atZone(ZoneOffset.UTC).toLocalDate();
    }

    private String normalizeCurrency(String currency) {
        return currency != null && !currency.isBlank() ? currency.trim().toUpperCase() : "USD";
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private String csvEscape(String value) {
        if (value == null) {
            return "";
        }
        String escaped = value.replace("\"", "\"\"");
        return '"' + escaped + '"';
    }

    private record TopProductAccumulator(BigDecimal qty, BigDecimal revenue, BigDecimal cogs) {
        TopProductAccumulator merge(TopProductAccumulator other) {
            return new TopProductAccumulator(
                    qty.add(other.qty),
                    revenue.add(other.revenue),
                    cogs.add(other.cogs));
        }
    }
}
