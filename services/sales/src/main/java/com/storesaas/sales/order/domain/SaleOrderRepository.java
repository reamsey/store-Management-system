package com.storesaas.sales.order.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface SaleOrderRepository extends JpaRepository<SaleOrder, UUID> {

    @Override
    @Query("SELECT o FROM SaleOrder o WHERE o.id = :id")
    Optional<SaleOrder> findById(@Param("id") UUID id);

    @Override
    @Query("SELECT CASE WHEN COUNT(o) > 0 THEN true ELSE false END FROM SaleOrder o WHERE o.id = :id")
    boolean existsById(@Param("id") UUID id);

    @Query("""
            SELECT o FROM SaleOrder o
            WHERE (:status IS NULL OR o.status = :status)
              AND (:branchId IS NULL OR o.branchId = :branchId)
            """)
    Page<SaleOrder> search(
            @Param("status") SaleOrderStatus status,
            @Param("branchId") UUID branchId,
            Pageable pageable);
}
