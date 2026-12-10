package com.storesaas.reporting.dashboard.api;

import com.storesaas.platform.web.ApiResponse;
import com.storesaas.reporting.dashboard.api.ReportDtos.DailyClosingReportDto;
import com.storesaas.reporting.dashboard.api.ReportDtos.DashboardSummaryDto;
import com.storesaas.reporting.dashboard.api.ReportDtos.ProfitReportDto;
import com.storesaas.reporting.dashboard.api.ReportDtos.PurchaseReportRowDto;
import com.storesaas.reporting.dashboard.api.ReportDtos.SalesReportRowDto;
import com.storesaas.reporting.dashboard.api.ReportDtos.StockSnapshotDto;
import com.storesaas.reporting.dashboard.application.ReportingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1/reports")
@Tag(name = "Reporting", description = "Analytics dashboard, sales, purchase, stock valuation, profit, and daily closing reports")
public class ReportingController {

    private final ReportingService reportingService;

    public ReportingController(ReportingService reportingService) {
        this.reportingService = reportingService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get cached tenant analytics dashboard summary")
    public ApiResponse<DashboardSummaryDto> dashboard(
            @RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(name = "branchId", required = false) UUID branchId) {
        return ApiResponse.ok(reportingService.getDashboard(fromDate, toDate, branchId));
    }

    @GetMapping("/sales")
    @Operation(summary = "Get sales report rows")
    public ApiResponse<List<SalesReportRowDto>> salesReport(
            @RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(name = "branchId", required = false) UUID branchId) {
        return ApiResponse.ok(reportingService.getSalesReport(fromDate, toDate, branchId));
    }

    @GetMapping("/sales/export")
    @Operation(summary = "Export sales report as CSV")
    public ResponseEntity<byte[]> exportSalesCsv(
            @RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(name = "branchId", required = false) UUID branchId) {
        byte[] csvBytes = reportingService.exportSalesCsv(fromDate, toDate, branchId).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"sales-report.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csvBytes);
    }

    @GetMapping("/purchases")
    @Operation(summary = "Get purchase cost report rows")
    public ApiResponse<List<PurchaseReportRowDto>> purchasesReport(
            @RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(name = "branchId", required = false) UUID branchId) {
        return ApiResponse.ok(reportingService.getPurchasesReport(fromDate, toDate, branchId));
    }

    @GetMapping("/stock")
    @Operation(summary = "Get stock snapshot valuation report")
    public ApiResponse<List<StockSnapshotDto>> stockReport(
            @RequestParam(name = "lowStockOnly", defaultValue = "false") boolean lowStockOnly) {
        return ApiResponse.ok(reportingService.getStockReport(lowStockOnly));
    }

    @GetMapping("/profit")
    @Operation(summary = "Get COGS and gross profit margin report")
    public ApiResponse<ProfitReportDto> profitReport(
            @RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(name = "branchId", required = false) UUID branchId) {
        return ApiResponse.ok(reportingService.getProfitReport(fromDate, toDate, branchId));
    }

    @GetMapping("/daily-closing")
    @Operation(summary = "Get end-of-day sales and payment breakdown report")
    public ApiResponse<DailyClosingReportDto> dailyClosing(
            @RequestParam(name = "reportDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate reportDate) {
        return ApiResponse.ok(reportingService.getDailyClosingReport(reportDate));
    }
}
