package com.storesaas.inventory.stock.domain;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StockBalanceRepository extends JpaRepository<StockBalance, UUID> {

    @Override
    @Query("SELECT b FROM StockBalance b WHERE b.id = :id")
    Optional<StockBalance> findById(@Param("id") UUID id);

    @Override
    @Query("SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END FROM StockBalance b WHERE b.id = :id")
    boolean existsById(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT b FROM StockBalance b
            WHERE b.locationId = :locationId
              AND b.productId = :productId
              AND ((:variantId IS NULL AND b.variantId IS NULL) OR b.variantId = :variantId)
            """)
    Optional<StockBalance> findForUpdate(
            @Param("locationId") UUID locationId,
            @Param("productId") UUID productId,
            @Param("variantId") UUID variantId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT b FROM StockBalance b
            WHERE b.productId = :productId
              AND ((:variantId IS NULL AND b.variantId IS NULL) OR b.variantId = :variantId)
              AND (:branchId IS NULL OR b.locationId IN (
                  SELECT w.id FROM WarehouseLocation w WHERE w.branchId = :branchId AND w.active = true
              ))
            ORDER BY b.available DESC, b.updatedAt DESC
            """)
    List<StockBalance> findBranchBalancesForUpdate(
            @Param("branchId") UUID branchId,
            @Param("productId") UUID productId,
            @Param("variantId") UUID variantId);

    @Query("""
            SELECT b FROM StockBalance b
            WHERE (:locationId IS NULL OR b.locationId = :locationId)
              AND (:productId IS NULL OR b.productId = :productId)
            """)
    Page<StockBalance> search(
            @Param("locationId") UUID locationId,
            @Param("productId") UUID productId,
            Pageable pageable);
}
