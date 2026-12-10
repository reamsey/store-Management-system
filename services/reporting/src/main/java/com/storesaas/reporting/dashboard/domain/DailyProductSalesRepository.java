package com.storesaas.reporting.dashboard.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DailyProductSalesRepository extends JpaRepository<DailyProductSales, UUID> {

    Optional<DailyProductSales> findByReportDateAndProductId(LocalDate reportDate, UUID productId);

    @Query("""
            SELECT p FROM DailyProductSales p
            WHERE p.reportDate >= :fromDate
              AND p.reportDate <= :toDate
            """)
    List<DailyProductSales> findInRange(@Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);
}
