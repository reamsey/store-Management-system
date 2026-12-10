package com.storesaas.purchase.order.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, UUID> {

    @Override
    @Query("SELECT po FROM PurchaseOrder po WHERE po.id = :id")
    Optional<PurchaseOrder> findById(@Param("id") UUID id);

    @Override
    @Query("SELECT CASE WHEN COUNT(po) > 0 THEN true ELSE false END FROM PurchaseOrder po WHERE po.id = :id")
    boolean existsById(@Param("id") UUID id);

    @Query("""
            SELECT po FROM PurchaseOrder po
            WHERE (:status IS NULL OR po.status = :status)
              AND (:supplierId IS NULL OR po.supplierId = :supplierId)
            """)
    Page<PurchaseOrder> search(
            @Param("status") PurchaseOrderStatus status,
            @Param("supplierId") UUID supplierId,
            Pageable pageable);
}
