package com.storesaas.inventory.stock.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface StockTransferRepository extends JpaRepository<StockTransfer, UUID> {
}
