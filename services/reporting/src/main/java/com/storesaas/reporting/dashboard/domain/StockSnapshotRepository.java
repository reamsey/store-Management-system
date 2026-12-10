package com.storesaas.reporting.dashboard.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StockSnapshotRepository extends JpaRepository<StockSnapshot, UUID> {

    @Query("""
            SELECT s FROM StockSnapshot s
            WHERE s.locationId = :locationId
              AND s.productId = :productId
              AND ((:variantId IS NULL AND s.variantId IS NULL) OR s.variantId = :variantId)
            """)
    Optional<StockSnapshot> findKey(
            @Param("locationId") UUID locationId,
            @Param("productId") UUID productId,
            @Param("variantId") UUID variantId);

    @Query("SELECT COUNT(s) FROM StockSnapshot s WHERE s.lowStock = true")
    long countLowStock();

    @Query("SELECT s FROM StockSnapshot s WHERE (:lowStockOnly = false OR s.lowStock = true)")
    List<StockSnapshot> findFiltered(@Param("lowStockOnly") boolean lowStockOnly);
}
