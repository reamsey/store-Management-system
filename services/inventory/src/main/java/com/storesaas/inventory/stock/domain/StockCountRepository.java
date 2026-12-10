package com.storesaas.inventory.stock.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface StockCountRepository extends JpaRepository<StockCount, UUID> {

    @Override
    @Query("SELECT c FROM StockCount c WHERE c.id = :id")
    Optional<StockCount> findById(@Param("id") UUID id);
}
