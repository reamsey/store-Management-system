package com.storesaas.inventory.stock.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface StockMovementRepository extends JpaRepository<StockMovement, UUID> {

    @Query("""
            SELECT m FROM StockMovement m
            WHERE (:locationId IS NULL OR m.locationId = :locationId)
              AND (:productId IS NULL OR m.productId = :productId)
            """)
    Page<StockMovement> search(
            @Param("locationId") UUID locationId,
            @Param("productId") UUID productId,
            Pageable pageable);
}
