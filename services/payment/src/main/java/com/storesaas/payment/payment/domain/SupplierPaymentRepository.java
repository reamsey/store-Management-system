package com.storesaas.payment.payment.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface SupplierPaymentRepository extends JpaRepository<SupplierPayment, UUID> {

    @Query("SELECT sp FROM SupplierPayment sp WHERE (:poId IS NULL OR sp.purchaseOrderId = :poId)")
    Page<SupplierPayment> search(@Param("poId") UUID purchaseOrderId, Pageable pageable);
}
