package com.storesaas.inventory.stock.application;

import com.storesaas.inventory.common.api.InventoryDtos.CreateAdjustmentRequest;
import com.storesaas.inventory.common.api.InventoryDtos.CreateLocationRequest;
import com.storesaas.inventory.common.api.InventoryDtos.CreateStockCountRequest;
import com.storesaas.inventory.common.api.InventoryDtos.CreateTransferRequest;
import com.storesaas.inventory.common.api.InventoryDtos.StockAdjustmentDto;
import com.storesaas.inventory.common.api.InventoryDtos.StockBalanceDto;
import com.storesaas.inventory.common.api.InventoryDtos.StockCountDto;
import com.storesaas.inventory.common.api.InventoryDtos.StockMovementDto;
import com.storesaas.inventory.common.api.InventoryDtos.StockTransferDto;
import com.storesaas.inventory.common.api.InventoryDtos.WarehouseLocationDto;
import com.storesaas.inventory.common.application.InventoryMapper;
import com.storesaas.inventory.common.application.PaginationSupport;
import com.storesaas.inventory.common.domain.InventoryErrorCode;
import com.storesaas.inventory.events.infrastructure.InventoryEventPublisher;
import com.storesaas.inventory.location.domain.WarehouseLocation;
import com.storesaas.inventory.location.domain.WarehouseLocationRepository;
import com.storesaas.inventory.stock.domain.StockAdjustment;
import com.storesaas.inventory.stock.domain.StockAdjustmentRepository;
import com.storesaas.inventory.stock.domain.StockBalance;
import com.storesaas.inventory.stock.domain.StockBalanceRepository;
import com.storesaas.inventory.stock.domain.StockCount;
import com.storesaas.inventory.stock.domain.StockCountRepository;
import com.storesaas.inventory.stock.domain.StockCountStatus;
import com.storesaas.inventory.stock.domain.StockMovement;
import com.storesaas.inventory.stock.domain.StockMovementRepository;
import com.storesaas.inventory.stock.domain.StockMovementType;
import com.storesaas.inventory.stock.domain.StockTransfer;
import com.storesaas.inventory.stock.domain.StockTransferRepository;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class InventoryService {

    public record StockLineMutation(UUID productId, UUID variantId, BigDecimal qty, BigDecimal unitCost) {
    }

    private final WarehouseLocationRepository locationRepository;
    private final StockBalanceRepository balanceRepository;
    private final StockMovementRepository movementRepository;
    private final StockAdjustmentRepository adjustmentRepository;
    private final StockTransferRepository transferRepository;
    private final StockCountRepository countRepository;
    private final InventoryMapper mapper;
    private final InventoryEventPublisher eventPublisher;
    private final BigDecimal defaultReorderLevel;

    public InventoryService(
            WarehouseLocationRepository locationRepository,
            StockBalanceRepository balanceRepository,
            StockMovementRepository movementRepository,
            StockAdjustmentRepository adjustmentRepository,
            StockTransferRepository transferRepository,
            StockCountRepository countRepository,
            InventoryMapper mapper,
            InventoryEventPublisher eventPublisher,
            @Value("${inventory.default-reorder-level:5.000}") BigDecimal defaultReorderLevel) {
        this.locationRepository = locationRepository;
        this.balanceRepository = balanceRepository;
        this.movementRepository = movementRepository;
        this.adjustmentRepository = adjustmentRepository;
        this.transferRepository = transferRepository;
        this.countRepository = countRepository;
        this.mapper = mapper;
        this.eventPublisher = eventPublisher;
        this.defaultReorderLevel = defaultReorderLevel;
    }

    @Transactional(readOnly = true)
    public PageResponse<WarehouseLocationDto> listLocations(UUID branchId, PageRequestParams params) {
        Page<WarehouseLocation> page = locationRepository.search(branchId, PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, mapper::toLocationDto);
    }

    @Transactional
    public WarehouseLocationDto createLocation(CreateLocationRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (locationRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException(InventoryErrorCode.LOCATION_CODE_EXISTS, "Location code exists: " + code);
        }
        WarehouseLocation location = new WarehouseLocation();
        location.setBusinessId(TenantContext.requireBusinessId());
        location.setBranchId(request.branchId());
        location.setCode(code);
        location.setName(request.name().trim());
        location.setDefaultLocation(request.defaultLocation());
        location.setActive(true);
        return mapper.toLocationDto(locationRepository.save(location));
    }

    @Transactional(readOnly = true)
    public PageResponse<StockBalanceDto> listBalances(UUID locationId, UUID productId, PageRequestParams params) {
        Page<StockBalance> page = balanceRepository.search(locationId, productId, PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, mapper::toBalanceDto);
    }

    @Transactional(readOnly = true)
    public PageResponse<StockMovementDto> listMovements(UUID locationId, UUID productId, PageRequestParams params) {
        Page<StockMovement> page = movementRepository.search(locationId, productId, PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, mapper::toMovementDto);
    }

    @Transactional
    public void recordStockIn(
            UUID branchId,
            UUID requestedLocationId,
            String referenceType,
            UUID referenceId,
            List<StockLineMutation> lines) {
        UUID locationId = resolveOrCreateLocation(branchId, requestedLocationId);
        for (StockLineMutation line : lines) {
            StockBalance balance = lockOrCreateBalance(locationId, line.productId(), line.variantId());
            BigDecimal cost = line.unitCost() != null ? line.unitCost() : balance.getAverageUnitCost();
            balance.increase(line.qty(), cost);
            StockBalance saved = balanceRepository.save(balance);
            recordMovementAndPublish(
                    saved,
                    StockMovementType.IN,
                    referenceType,
                    referenceId,
                    line.qty(),
                    cost,
                    "Stock IN from " + referenceType);
        }
    }

    @Transactional
    public void recordStockOut(
            UUID branchId,
            UUID requestedLocationId,
            String referenceType,
            UUID referenceId,
            List<StockLineMutation> lines) {
        recordStockOut(branchId, requestedLocationId, referenceType, referenceId, lines, false);
    }

    @Transactional
    public void recordStockOut(
            UUID branchId,
            UUID requestedLocationId,
            String referenceType,
            UUID referenceId,
            List<StockLineMutation> lines,
            boolean allowNegativeStock) {
        if (requestedLocationId != null) {
            UUID locationId = resolveOrCreateLocation(branchId, requestedLocationId);
            for (StockLineMutation line : lines) {
                StockBalance balance = lockOrCreateBalance(locationId, line.productId(), line.variantId());
                deductBalance(balance, line.qty(), line.unitCost(), referenceType, referenceId, allowNegativeStock);
            }
            return;
        }

        for (StockLineMutation line : lines) {
            List<StockBalance> candidates = balanceRepository.findBranchBalancesForUpdate(
                    branchId, line.productId(), line.variantId());
            if (candidates.isEmpty()) {
                UUID fallbackLocationId = resolveOrCreateLocation(branchId, null);
                StockBalance balance = lockOrCreateBalance(fallbackLocationId, line.productId(), line.variantId());
                deductBalance(balance, line.qty(), line.unitCost(), referenceType, referenceId, allowNegativeStock);
                continue;
            }

            BigDecimal totalAvailable = candidates.stream()
                    .map(StockBalance::getAvailable)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (!allowNegativeStock && totalAvailable.compareTo(line.qty()) < 0) {
                candidates.getFirst().decrease(line.qty(), false);
            }

            BigDecimal remaining = line.qty();
            for (StockBalance candidate : candidates) {
                if (remaining.signum() <= 0) {
                    break;
                }
                BigDecimal available = candidate.getAvailable();
                if (available.signum() <= 0) {
                    continue;
                }
                BigDecimal deductQty = available.min(remaining);
                deductBalance(candidate, deductQty, line.unitCost(), referenceType, referenceId, allowNegativeStock);
                remaining = remaining.subtract(deductQty);
            }
            if (remaining.signum() > 0 && allowNegativeStock) {
                deductBalance(candidates.getFirst(), remaining, line.unitCost(), referenceType, referenceId, true);
            }
        }
    }

    private void deductBalance(
            StockBalance balance,
            BigDecimal qty,
            BigDecimal requestedUnitCost,
            String referenceType,
            UUID referenceId,
            boolean allowNegativeStock) {
        balance.decrease(qty, allowNegativeStock);
        StockBalance saved = balanceRepository.save(balance);
        BigDecimal cost = requestedUnitCost != null ? requestedUnitCost : saved.getAverageUnitCost();
        recordMovementAndPublish(
                saved,
                StockMovementType.OUT,
                referenceType,
                referenceId,
                qty,
                cost,
                "Stock OUT from " + referenceType);
    }

    @Transactional
    public StockAdjustmentDto adjustStock(CreateAdjustmentRequest request) {
        requireLocationExists(request.locationId());
        StockAdjustment adjustment = new StockAdjustment();
        adjustment.setBusinessId(TenantContext.requireBusinessId());
        adjustment.setLocationId(request.locationId());
        adjustment.setProductId(request.productId());
        adjustment.setVariantId(request.variantId());
        adjustment.setDeltaQty(request.deltaQty());
        adjustment.setReason(request.reason().trim());
        StockAdjustment savedAdj = adjustmentRepository.save(adjustment);

        StockBalance balance = lockOrCreateBalance(request.locationId(), request.productId(), request.variantId());
        balance.adjustBy(request.deltaQty());
        StockBalance savedBalance = balanceRepository.save(balance);
        recordMovementAndPublish(
                savedBalance,
                StockMovementType.ADJUSTMENT,
                "ADJUSTMENT",
                savedAdj.getId(),
                request.deltaQty(),
                savedBalance.getAverageUnitCost(),
                request.reason().trim());
        return mapper.toAdjustmentDto(savedAdj);
    }

    @Transactional
    public StockTransferDto transferStock(CreateTransferRequest request) {
        if (request.fromLocationId().equals(request.toLocationId())) {
            throw new BusinessException(InventoryErrorCode.SAME_TRANSFER_LOCATION);
        }
        requireLocationExists(request.fromLocationId());
        requireLocationExists(request.toLocationId());

        StockTransfer transfer = new StockTransfer();
        transfer.setBusinessId(TenantContext.requireBusinessId());
        transfer.setFromLocationId(request.fromLocationId());
        transfer.setToLocationId(request.toLocationId());
        transfer.setProductId(request.productId());
        transfer.setVariantId(request.variantId());
        transfer.setQty(request.qty());
        transfer.setNotes(request.notes() == null ? null : request.notes().trim());
        StockTransfer savedTransfer = transferRepository.save(transfer);

        // Lock locations in canonical UUID order to prevent deadlocks across concurrent opposing transfers.
        boolean fromFirst = request.fromLocationId().compareTo(request.toLocationId()) < 0;
        StockBalance fromBalance;
        StockBalance toBalance;
        if (fromFirst) {
            fromBalance = lockOrCreateBalance(request.fromLocationId(), request.productId(), request.variantId());
            toBalance = lockOrCreateBalance(request.toLocationId(), request.productId(), request.variantId());
        } else {
            toBalance = lockOrCreateBalance(request.toLocationId(), request.productId(), request.variantId());
            fromBalance = lockOrCreateBalance(request.fromLocationId(), request.productId(), request.variantId());
        }

        BigDecimal unitCost = fromBalance.getAverageUnitCost();
        fromBalance.decrease(request.qty());
        toBalance.increase(request.qty(), unitCost);

        StockBalance savedFrom = balanceRepository.save(fromBalance);
        StockBalance savedTo = balanceRepository.save(toBalance);

        recordMovementAndPublish(
                savedFrom, StockMovementType.TRANSFER_OUT, "TRANSFER", savedTransfer.getId(),
                request.qty(), unitCost, "Transfer out");
        recordMovementAndPublish(
                savedTo, StockMovementType.TRANSFER_IN, "TRANSFER", savedTransfer.getId(),
                request.qty(), unitCost, "Transfer in");

        return mapper.toTransferDto(savedTransfer);
    }

    @Transactional
    public StockCountDto createStockCount(CreateStockCountRequest request) {
        requireLocationExists(request.locationId());
        StockBalance balance = lockOrCreateBalance(request.locationId(), request.productId(), request.variantId());
        StockCount count = new StockCount();
        count.setBusinessId(TenantContext.requireBusinessId());
        count.setLocationId(request.locationId());
        count.setProductId(request.productId());
        count.setVariantId(request.variantId());
        count.setSystemQty(balance.getOnHand());
        count.setCountedQty(request.countedQty());
        count.setVarianceQty(request.countedQty().subtract(balance.getOnHand()));
        count.setStatus(StockCountStatus.DRAFT);
        return mapper.toCountDto(countRepository.save(count));
    }

    @Transactional
    public StockCountDto approveStockCount(UUID countId) {
        StockCount count = countRepository.findById(countId)
                .orElseThrow(() -> new BusinessException(InventoryErrorCode.STOCK_COUNT_NOT_FOUND));
        if (count.getStatus() == StockCountStatus.APPROVED) {
            throw new BusinessException(InventoryErrorCode.STOCK_COUNT_ALREADY_APPROVED);
        }
        StockBalance balance = lockOrCreateBalance(count.getLocationId(), count.getProductId(), count.getVariantId());
        BigDecimal delta = count.getCountedQty().subtract(balance.getOnHand());
        count.setSystemQty(balance.getOnHand());
        count.setVarianceQty(delta);
        count.setStatus(StockCountStatus.APPROVED);
        count.setApprovedAt(Instant.now());
        StockCount savedCount = countRepository.save(count);

        if (delta.signum() != 0) {
            balance.adjustBy(delta);
            StockBalance savedBalance = balanceRepository.save(balance);
            recordMovementAndPublish(
                    savedBalance,
                    StockMovementType.COUNT,
                    "STOCK_COUNT",
                    savedCount.getId(),
                    delta,
                    savedBalance.getAverageUnitCost(),
                    "Stock count variance approval");
        }
        return mapper.toCountDto(savedCount);
    }

    private void recordMovementAndPublish(
            StockBalance balance,
            StockMovementType type,
            String refType,
            UUID refId,
            BigDecimal qty,
            BigDecimal unitCost,
            String notes) {
        StockMovement movement = new StockMovement();
        movement.setBusinessId(balance.getBusinessId());
        movement.setLocationId(balance.getLocationId());
        movement.setProductId(balance.getProductId());
        movement.setVariantId(balance.getVariantId());
        movement.setMovementType(type);
        movement.setReferenceType(refType);
        movement.setReferenceId(refId);
        movement.setQty(qty);
        movement.setUnitCost(unitCost == null ? BigDecimal.ZERO : unitCost);
        movement.setBalanceAfter(balance.getOnHand());
        movement.setNotes(notes);
        movementRepository.save(movement);

        eventPublisher.publishStockChanged(balance, type, refType, refId, qty, movement.getUnitCost());
    }

    private StockBalance lockOrCreateBalance(UUID locationId, UUID productId, UUID variantId) {
        return balanceRepository.findForUpdate(locationId, productId, variantId)
                .orElseGet(() -> {
                    StockBalance created = new StockBalance();
                    created.setBusinessId(TenantContext.requireBusinessId());
                    created.setLocationId(locationId);
                    created.setProductId(productId);
                    created.setVariantId(variantId);
                    created.setReorderLevel(defaultReorderLevel);
                    return balanceRepository.saveAndFlush(created);
                });
    }

    private void requireLocationExists(UUID locationId) {
        if (!locationRepository.existsById(locationId)) {
            throw new BusinessException(InventoryErrorCode.LOCATION_NOT_FOUND);
        }
    }

    private UUID resolveOrCreateLocation(UUID branchId, UUID requestedLocationId) {
        if (requestedLocationId != null && locationRepository.existsById(requestedLocationId)) {
            return requestedLocationId;
        }
        if (requestedLocationId != null) {
            WarehouseLocation created = new WarehouseLocation();
            created.setBusinessId(TenantContext.requireBusinessId());
            created.setBranchId(branchId != null ? branchId : UUID.randomUUID());
            created.setCode("LOC-" + requestedLocationId.toString().substring(0, 8).toUpperCase(Locale.ROOT));
            created.setName("Auto Location");
            created.setDefaultLocation(true);
            return locationRepository.saveAndFlush(created).getId();
        }
        UUID resolvedBranch = branchId != null ? branchId : UUID.randomUUID();
        return locationRepository.findFirstByBranchIdAndDefaultLocationTrue(resolvedBranch)
                .or(() -> locationRepository.findFirstByBranchIdOrderByCreatedAtAsc(resolvedBranch))
                .orElseGet(() -> {
                    WarehouseLocation loc = new WarehouseLocation();
                    loc.setBusinessId(TenantContext.requireBusinessId());
                    loc.setBranchId(resolvedBranch);
                    loc.setCode("MAIN-" + resolvedBranch.toString().substring(0, 8).toUpperCase(Locale.ROOT));
                    loc.setName("Main Store Warehouse");
                    loc.setDefaultLocation(true);
                    return locationRepository.saveAndFlush(loc);
                })
                .getId();
    }
}
