package com.storesaas.purchase.order.application;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import com.storesaas.purchase.clients.infrastructure.ProcurementReferenceValidator;
import com.storesaas.purchase.common.api.PurchaseDtos.CreateGoodsReceiptRequest;
import com.storesaas.purchase.common.api.PurchaseDtos.CreatePurchaseOrderRequest;
import com.storesaas.purchase.common.api.PurchaseDtos.CreatePurchaseReturnRequest;
import com.storesaas.purchase.common.api.PurchaseDtos.GoodsReceiptDto;
import com.storesaas.purchase.common.api.PurchaseDtos.OrderLineInput;
import com.storesaas.purchase.common.api.PurchaseDtos.PurchaseOrderDto;
import com.storesaas.purchase.common.api.PurchaseDtos.PurchaseReturnDto;
import com.storesaas.purchase.common.api.PurchaseDtos.ReceiptLineInput;
import com.storesaas.purchase.common.api.PurchaseDtos.ReturnLineInput;
import com.storesaas.purchase.common.application.PaginationSupport;
import com.storesaas.purchase.common.application.PurchaseMapper;
import com.storesaas.purchase.common.domain.PurchaseErrorCode;
import com.storesaas.purchase.events.infrastructure.PurchaseEventPublisher;
import com.storesaas.purchase.order.domain.PurchaseOrder;
import com.storesaas.purchase.order.domain.PurchaseOrderLine;
import com.storesaas.purchase.order.domain.PurchaseOrderRepository;
import com.storesaas.purchase.order.domain.PurchaseOrderStatus;
import com.storesaas.purchase.receipt.domain.GoodsReceipt;
import com.storesaas.purchase.receipt.domain.GoodsReceiptLine;
import com.storesaas.purchase.receipt.domain.GoodsReceiptRepository;
import com.storesaas.purchase.returns.domain.PurchaseReturn;
import com.storesaas.purchase.returns.domain.PurchaseReturnLine;
import com.storesaas.purchase.returns.domain.PurchaseReturnRepository;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.UUID;

@Service
public class PurchaseService {

    private final PurchaseOrderRepository orderRepository;
    private final GoodsReceiptRepository receiptRepository;
    private final PurchaseReturnRepository returnRepository;
    private final ProcurementReferenceValidator referenceValidator;
    private final PurchaseMapper mapper;
    private final PurchaseEventPublisher eventPublisher;

    public PurchaseService(
            PurchaseOrderRepository orderRepository,
            GoodsReceiptRepository receiptRepository,
            PurchaseReturnRepository returnRepository,
            ProcurementReferenceValidator referenceValidator,
            PurchaseMapper mapper,
            PurchaseEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.receiptRepository = receiptRepository;
        this.returnRepository = returnRepository;
        this.referenceValidator = referenceValidator;
        this.mapper = mapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public PageResponse<PurchaseOrderDto> listOrders(PurchaseOrderStatus status, UUID supplierId, PageRequestParams params) {
        Page<PurchaseOrder> page = orderRepository.search(status, supplierId, PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, mapper::toOrderDto);
    }

    @Transactional(readOnly = true)
    public PurchaseOrderDto getOrder(UUID id) {
        return mapper.toOrderDto(requireOrder(id));
    }

    @Transactional
    public PurchaseOrderDto createOrder(CreatePurchaseOrderRequest request) {
        referenceValidator.validateSupplier(request.supplierId());
        referenceValidator.validateProducts(request.lines().stream().map(OrderLineInput::productId).toList());

        PurchaseOrder order = new PurchaseOrder();
        order.setBusinessId(TenantContext.requireBusinessId());
        order.setOrderNumber("PO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        order.setSupplierId(request.supplierId());
        order.setBranchId(request.branchId());
        order.setCurrency(request.currency() == null || request.currency().isBlank()
                ? "USD" : request.currency().trim().toUpperCase(Locale.ROOT));
        order.setExpectedDate(request.expectedDate());
        order.setNotes(request.notes() == null ? null : request.notes().trim());
        order.setStatus(PurchaseOrderStatus.DRAFT);

        BigDecimal total = BigDecimal.ZERO;
        for (OrderLineInput input : request.lines()) {
            PurchaseOrderLine line = new PurchaseOrderLine();
            line.setProductId(input.productId());
            line.setVariantId(input.variantId());
            line.setQtyOrdered(input.qtyOrdered());
            line.setQtyReceived(BigDecimal.ZERO);
            line.setUnitCost(input.unitCost());
            BigDecimal lineTotal = input.qtyOrdered().multiply(input.unitCost()).setScale(2, RoundingMode.HALF_UP);
            line.setLineTotal(lineTotal);
            total = total.add(lineTotal);
            order.addLine(line);
        }
        order.setTotalAmount(total);
        return mapper.toOrderDto(orderRepository.save(order));
    }

    @Transactional
    public PurchaseOrderDto approveOrder(UUID id) {
        PurchaseOrder order = requireOrder(id);
        order.approve();
        return mapper.toOrderDto(orderRepository.save(order));
    }

    @Transactional
    public PurchaseOrderDto cancelOrder(UUID id) {
        PurchaseOrder order = requireOrder(id);
        order.cancel();
        return mapper.toOrderDto(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public PageResponse<GoodsReceiptDto> listReceipts(UUID purchaseOrderId, PageRequestParams params) {
        Page<GoodsReceipt> page = receiptRepository.search(purchaseOrderId, PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, mapper::toReceiptDto);
    }

    @Transactional
    public GoodsReceiptDto createReceipt(CreateGoodsReceiptRequest request) {
        PurchaseOrder order = requireOrder(request.purchaseOrderId());
        GoodsReceipt receipt = new GoodsReceipt();
        receipt.setBusinessId(order.getBusinessId());
        receipt.setReceiptNumber("GR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        receipt.setPurchaseOrderId(order.getId());
        receipt.setBranchId(request.branchId());
        receipt.setLocationId(request.locationId());
        receipt.setNotes(request.notes() == null ? null : request.notes().trim());

        for (ReceiptLineInput input : request.lines()) {
            GoodsReceiptLine line = new GoodsReceiptLine();
            line.setProductId(input.productId());
            line.setVariantId(input.variantId());
            line.setQtyReceived(input.qtyReceived());
            line.setUnitCost(input.unitCost());
            receipt.addLine(line);
        }

        GoodsReceipt saved = receiptRepository.save(receipt);
        if (Boolean.TRUE.equals(request.confirmImmediately())) {
            return confirmReceiptInternal(saved, order);
        }
        return mapper.toReceiptDto(saved);
    }

    @Transactional
    public GoodsReceiptDto confirmReceipt(UUID receiptId) {
        GoodsReceipt receipt = receiptRepository.findById(receiptId)
                .orElseThrow(() -> new BusinessException(PurchaseErrorCode.RECEIPT_NOT_FOUND));
        PurchaseOrder order = requireOrder(receipt.getPurchaseOrderId());
        return confirmReceiptInternal(receipt, order);
    }

    private GoodsReceiptDto confirmReceiptInternal(GoodsReceipt receipt, PurchaseOrder order) {
        receipt.confirm();
        for (GoodsReceiptLine line : receipt.getLines()) {
            order.recordReceivedLine(line.getProductId(), line.getVariantId(), line.getQtyReceived());
        }
        order.refreshReceivingStatus();
        orderRepository.save(order);
        GoodsReceipt saved = receiptRepository.save(receipt);
        eventPublisher.publishGoodsReceived(saved);
        return mapper.toReceiptDto(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<PurchaseReturnDto> listReturns(PageRequestParams params) {
        Page<PurchaseReturn> page = returnRepository.searchAll(PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, mapper::toReturnDto);
    }

    @Transactional
    public PurchaseReturnDto createReturn(CreatePurchaseReturnRequest request) {
        referenceValidator.validateSupplier(request.supplierId());
        referenceValidator.validateProducts(request.lines().stream().map(ReturnLineInput::productId).toList());

        PurchaseReturn purchaseReturn = new PurchaseReturn();
        purchaseReturn.setBusinessId(TenantContext.requireBusinessId());
        purchaseReturn.setReturnNumber("PR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        purchaseReturn.setPurchaseOrderId(request.purchaseOrderId());
        purchaseReturn.setSupplierId(request.supplierId());
        purchaseReturn.setBranchId(request.branchId());
        purchaseReturn.setLocationId(request.locationId());
        purchaseReturn.setReason(request.reason() == null ? null : request.reason().trim());

        for (ReturnLineInput input : request.lines()) {
            PurchaseReturnLine line = new PurchaseReturnLine();
            line.setProductId(input.productId());
            line.setVariantId(input.variantId());
            line.setQtyReturned(input.qtyReturned());
            line.setUnitCost(input.unitCost());
            purchaseReturn.addLine(line);
        }

        PurchaseReturn saved = returnRepository.save(purchaseReturn);
        if (Boolean.TRUE.equals(request.confirmImmediately())) {
            saved.confirm();
            saved = returnRepository.save(saved);
            eventPublisher.publishReturnCreated(saved);
        }
        return mapper.toReturnDto(saved);
    }

    @Transactional
    public PurchaseReturnDto confirmReturn(UUID returnId) {
        PurchaseReturn purchaseReturn = returnRepository.findById(returnId)
                .orElseThrow(() -> new BusinessException(PurchaseErrorCode.RETURN_NOT_FOUND));
        purchaseReturn.confirm();
        PurchaseReturn saved = returnRepository.save(purchaseReturn);
        eventPublisher.publishReturnCreated(saved);
        return mapper.toReturnDto(saved);
    }

    private PurchaseOrder requireOrder(UUID id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new BusinessException(PurchaseErrorCode.ORDER_NOT_FOUND));
    }
}
