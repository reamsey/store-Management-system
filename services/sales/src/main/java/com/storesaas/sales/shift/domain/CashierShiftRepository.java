package com.storesaas.sales.shift.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CashierShiftRepository extends JpaRepository<CashierShift, UUID> {

    @Override
    @Query("SELECT s FROM CashierShift s WHERE s.id = :id")
    Optional<CashierShift> findById(@Param("id") UUID id);

    Optional<CashierShift> findFirstByBranchIdAndCashierUserIdAndStatus(
            UUID branchId,
            String cashierUserId,
            ShiftStatus status);

    Optional<CashierShift> findFirstByCashierUserIdAndStatusOrderByOpenedAtDesc(
            String cashierUserId,
            ShiftStatus status);

    @Query("""
            SELECT s FROM CashierShift s
            WHERE (:branchId IS NULL OR s.branchId = :branchId)
              AND (:cashierUserId IS NULL OR s.cashierUserId = :cashierUserId)
            """)
    Page<CashierShift> search(
            @Param("branchId") UUID branchId,
            @Param("cashierUserId") String cashierUserId,
            Pageable pageable);
}
