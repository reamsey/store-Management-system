package com.storesaas.reporting.dashboard.application;

import com.storesaas.reporting.dashboard.api.ReportDtos.DailyClosingPaymentDto;
import com.storesaas.reporting.dashboard.api.ReportDtos.PurchaseReportRowDto;
import com.storesaas.reporting.dashboard.api.ReportDtos.SalesReportRowDto;
import com.storesaas.reporting.dashboard.api.ReportDtos.StockSnapshotDto;
import com.storesaas.reporting.dashboard.domain.DailyPaymentSummary;
import com.storesaas.reporting.dashboard.domain.DailyPurchaseSummary;
import com.storesaas.reporting.dashboard.domain.DailySalesSummary;
import com.storesaas.reporting.dashboard.domain.StockSnapshot;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ReportingMapper {

    SalesReportRowDto toSalesRowDto(DailySalesSummary entity);

    PurchaseReportRowDto toPurchaseRowDto(DailyPurchaseSummary entity);

    @Mapping(target = "stockValue", expression = "java(entity.getOnHand().multiply(entity.getUnitCost()).setScale(2, java.math.RoundingMode.HALF_UP))")
    StockSnapshotDto toStockSnapshotDto(StockSnapshot entity);

    DailyClosingPaymentDto toClosingPaymentDto(DailyPaymentSummary entity);
}
