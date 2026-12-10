package com.storesaas.sales.receipt.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ReceiptRepository extends JpaRepository<Receipt, UUID> {

    Optional<Receipt> findBySaleOrderId(UUID saleOrderId);

    @Query("SELECT r FROM Receipt r WHERE UPPER(r.receiptNumber) = UPPER(:receiptNumber)")
    Optional<Receipt> findByReceiptNumberIgnoreCase(@Param("receiptNumber") String receiptNumber);
}
