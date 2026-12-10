package com.storesaas.reporting.dashboard.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DailyPurchaseSummaryRepository extends JpaRepository<DailyPurchaseSummary, UUID> {

    Optional<DailyPurchaseSummary> findByReportDateAndBranchId(LocalDate reportDate, UUID branchId);

    @Query("""
            SELECT p FROM DailyPurchaseSummary p
            WHERE p.reportDate >= :fromDate
              AND p.reportDate <= :toDate
              AND (:branchId IS NULL OR p.branchId = :branchId)
            ORDER BY p.reportDate DESC
            """)
    List<DailyPurchaseSummary> findInRange(
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("branchId") UUID branchId);
}
