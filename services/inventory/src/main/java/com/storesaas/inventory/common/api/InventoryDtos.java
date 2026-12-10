package com.storesaas.inventory.common.api;

import com.storesaas.inventory.stock.domain.StockCountStatus;
import com.storesaas.inventory.stock.domain.StockMovementType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class InventoryDtos {

    private InventoryDtos() {
    }

    public record CreateLocationRequest(
            @NotNull UUID branchId,
            @NotBlank @Size(min = 2, max = 64) String code,
            @NotBlank @Size(max = 150) String name,
            boolean defaultLocation) {
    }

    public record WarehouseLocationDto(
            UUID id,
            String businessId,
            UUID branchId,
            String code,
            String name,
            boolean defaultLocation,
            boolean active,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record StockBalanceDto(
            UUID id,
            String businessId,
            UUID locationId,
            UUID productId,
            UUID variantId,
            BigDecimal onHand,
            BigDecimal reserved,
            BigDecimal available,
            BigDecimal reorderLevel,
            BigDecimal averageUnitCost,
            Instant updatedAt) {
    }

    public record StockMovementDto(
            UUID id,
            String businessId,
            UUID locationId,
            UUID productId,
            UUID variantId,
            StockMovementType movementType,
            String referenceType,
            UUID referenceId,
            BigDecimal qty,
            BigDecimal unitCost,
            BigDecimal balanceAfter,
            String notes,
            Instant createdAt) {
    }

    public record CreateAdjustmentRequest(
            @NotNull UUID locationId,
            @NotNull UUID productId,
            UUID variantId,
            @NotNull BigDecimal deltaQty,
            @NotBlank @Size(max = 255) String reason) {
    }

    public record StockAdjustmentDto(
            UUID id,
            String businessId,
            UUID locationId,
            UUID productId,
            UUID variantId,
            BigDecimal deltaQty,
            String reason,
            Instant createdAt) {
    }

    public record CreateTransferRequest(
            @NotNull UUID fromLocationId,
            @NotNull UUID toLocationId,
            @NotNull UUID productId,
            UUID variantId,
            @NotNull @DecimalMin("0.001") BigDecimal qty,
            @Size(max = 255) String notes) {
    }

    public record StockTransferDto(
            UUID id,
            String businessId,
            UUID fromLocationId,
            UUID toLocationId,
            UUID productId,
            UUID variantId,
            BigDecimal qty,
            String status,
            String notes,
            Instant createdAt) {
    }

    public record CreateStockCountRequest(
            @NotNull UUID locationId,
            @NotNull UUID productId,
            UUID variantId,
            @NotNull @DecimalMin("0.000") BigDecimal countedQty) {
    }

    public record StockCountDto(
            UUID id,
            String businessId,
            UUID locationId,
            UUID productId,
            UUID variantId,
            BigDecimal systemQty,
            BigDecimal countedQty,
            BigDecimal varianceQty,
            StockCountStatus status,
            Instant approvedAt,
            Instant createdAt) {
    }
}
