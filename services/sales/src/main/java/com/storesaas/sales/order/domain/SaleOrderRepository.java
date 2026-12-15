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
              AND (:shiftId IS NULL OR o.shiftId = :shiftId)
              AND (:cashierUserId IS NULL OR o.cashierUserId = :cashierUserId)
              AND (:productId IS NULL OR EXISTS (
                    SELECT 1 FROM SaleOrderLine l
                    WHERE l.saleOrder = o AND l.productId = :productId
              ))
              AND (:filterInvoice = false OR (
                    LOWER(o.saleNumber) LIKE :invoicePattern
                    OR (o.receiptNumber IS NOT NULL AND LOWER(o.receiptNumber) LIKE :invoicePattern)
              ))
            """)
    Page<SaleOrder> search(
            @Param("status") SaleOrderStatus status,
            @Param("branchId") UUID branchId,
            @Param("shiftId") UUID shiftId,
            @Param("cashierUserId") String cashierUserId,
            @Param("productId") UUID productId,
            @Param("filterInvoice") boolean filterInvoice,
            @Param("invoicePattern") String invoicePattern,
            Pageable pageable);
}
