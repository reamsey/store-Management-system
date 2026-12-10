package com.storesaas.sales.receipt.domain;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ReceiptSequenceRepository extends JpaRepository<ReceiptSequence, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT rs FROM ReceiptSequence rs WHERE rs.branchId = :branchId")
    Optional<ReceiptSequence> findByBranchIdForUpdate(@Param("branchId") UUID branchId);
}
