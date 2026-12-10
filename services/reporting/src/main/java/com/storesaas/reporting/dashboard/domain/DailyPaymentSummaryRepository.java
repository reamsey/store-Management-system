package com.storesaas.reporting.dashboard.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DailyPaymentSummaryRepository extends JpaRepository<DailyPaymentSummary, UUID> {

    Optional<DailyPaymentSummary> findByReportDateAndPaymentMethodAndCurrency(
            LocalDate reportDate, String paymentMethod, String currency);

    @Query("""
            SELECT p FROM DailyPaymentSummary p
            WHERE p.reportDate >= :fromDate
              AND p.reportDate <= :toDate
            ORDER BY p.reportDate DESC, p.paymentMethod ASC
            """)
    List<DailyPaymentSummary> findInRange(@Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);
}
