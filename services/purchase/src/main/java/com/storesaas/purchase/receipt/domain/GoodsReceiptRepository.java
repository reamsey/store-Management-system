package com.storesaas.purchase.receipt.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface GoodsReceiptRepository extends JpaRepository<GoodsReceipt, UUID> {

    @Override
    @Query("SELECT r FROM GoodsReceipt r WHERE r.id = :id")
    Optional<GoodsReceipt> findById(@Param("id") UUID id);

    @Query("SELECT r FROM GoodsReceipt r WHERE (:poId IS NULL OR r.purchaseOrderId = :poId)")
    Page<GoodsReceipt> search(@Param("poId") UUID purchaseOrderId, Pageable pageable);
}
