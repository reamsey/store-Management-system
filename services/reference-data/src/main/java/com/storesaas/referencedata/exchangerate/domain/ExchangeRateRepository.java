package com.storesaas.referencedata.exchangerate.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface ExchangeRateRepository extends JpaRepository<ExchangeRate, UUID> {

    @Override
    @Query("SELECT e FROM ExchangeRate e WHERE e.id = :id")
    Optional<ExchangeRate> findById(@Param("id") UUID id);

    @Override
    @Query("SELECT CASE WHEN COUNT(e) > 0 THEN true ELSE false END FROM ExchangeRate e WHERE e.id = :id")
    boolean existsById(@Param("id") UUID id);

    boolean existsByFromCurrencyIgnoreCaseAndToCurrencyIgnoreCaseAndEffectiveDate(
            String fromCurrency, String toCurrency, LocalDate effectiveDate);

    boolean existsByFromCurrencyIgnoreCaseAndToCurrencyIgnoreCaseAndEffectiveDateAndIdNot(
            String fromCurrency, String toCurrency, LocalDate effectiveDate, UUID id);

    Page<ExchangeRate> findByFromCurrencyIgnoreCaseAndToCurrencyIgnoreCase(
            String fromCurrency, String toCurrency, Pageable pageable);

    Optional<ExchangeRate> findTopByFromCurrencyIgnoreCaseAndToCurrencyIgnoreCaseAndActiveTrueAndEffectiveDateLessThanEqualOrderByEffectiveDateDescCreatedAtDesc(
            String fromCurrency, String toCurrency, LocalDate asOfDate);
}
