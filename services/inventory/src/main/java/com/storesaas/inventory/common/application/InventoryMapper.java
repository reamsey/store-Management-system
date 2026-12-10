package com.storesaas.inventory.common.application;

import com.storesaas.inventory.common.api.InventoryDtos.StockAdjustmentDto;
import com.storesaas.inventory.common.api.InventoryDtos.StockBalanceDto;
import com.storesaas.inventory.common.api.InventoryDtos.StockCountDto;
import com.storesaas.inventory.common.api.InventoryDtos.StockMovementDto;
import com.storesaas.inventory.common.api.InventoryDtos.StockTransferDto;
import com.storesaas.inventory.common.api.InventoryDtos.WarehouseLocationDto;
import com.storesaas.inventory.location.domain.WarehouseLocation;
import com.storesaas.inventory.stock.domain.StockAdjustment;
import com.storesaas.inventory.stock.domain.StockBalance;
import com.storesaas.inventory.stock.domain.StockCount;
import com.storesaas.inventory.stock.domain.StockMovement;
import com.storesaas.inventory.stock.domain.StockTransfer;
import org.mapstruct.Mapper;

@Mapper
public interface InventoryMapper {

    WarehouseLocationDto toLocationDto(WarehouseLocation entity);

    StockBalanceDto toBalanceDto(StockBalance entity);

    StockMovementDto toMovementDto(StockMovement entity);

    StockAdjustmentDto toAdjustmentDto(StockAdjustment entity);

    StockTransferDto toTransferDto(StockTransfer entity);

    StockCountDto toCountDto(StockCount entity);
}
