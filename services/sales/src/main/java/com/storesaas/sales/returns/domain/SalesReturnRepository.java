package com.storesaas.sales.returns.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface SalesReturnRepository extends JpaRepository<SalesReturn, UUID> {

    @Override
    @Query("SELECT r FROM SalesReturn r WHERE r.id = :id")
    Optional<SalesReturn> findById(@Param("id") UUID id);

    @Query("SELECT r FROM SalesReturn r WHERE (:saleOrderId IS NULL OR r.saleOrderId = :saleOrderId)")
    Page<SalesReturn> search(@Param("saleOrderId") UUID saleOrderId, Pageable pageable);
}
