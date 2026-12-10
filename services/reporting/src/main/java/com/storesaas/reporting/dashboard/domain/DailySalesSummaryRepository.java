package com.storesaas.reporting.dashboard.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DailySalesSummaryRepository extends JpaRepository<DailySalesSummary, UUID> {

    Optional<DailySalesSummary> findByReportDateAndBranchIdAndCashierIdAndCurrency(
            LocalDate reportDate, UUID branchId, String cashierId, String currency);

    @Query("""
            SELECT d FROM DailySalesSummary d
            WHERE d.reportDate >= :fromDate
              AND d.reportDate <= :toDate
              AND (:branchId IS NULL OR d.branchId = :branchId)
            ORDER BY d.reportDate DESC
            """)
    List<DailySalesSummary> findInRange(
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("branchId") UUID branchId);
}
