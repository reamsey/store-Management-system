package com.storesaas.sales.order.application;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.security.CurrentUserProvider;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import com.storesaas.sales.clients.infrastructure.SalesIntegrationGateway;
import com.storesaas.sales.common.api.SalesDtos.CloseShiftRequest;
import com.storesaas.sales.common.api.SalesDtos.CreateSaleOrderRequest;
import com.storesaas.sales.common.api.SalesDtos.CreateSalesReturnRequest;
import com.storesaas.sales.common.api.SalesDtos.OpenShiftRequest;
import com.storesaas.sales.common.api.SalesDtos.ReceiptDto;
import com.storesaas.sales.common.api.SalesDtos.ReturnLineInput;
import com.storesaas.sales.common.api.SalesDtos.SaleLineInput;
import com.storesaas.sales.common.api.SalesDtos.SaleOrderDto;
import com.storesaas.sales.common.api.SalesDtos.SalesReturnDto;
import com.storesaas.sales.common.api.SalesDtos.ShiftDto;
import com.storesaas.sales.common.application.PaginationSupport;
import com.storesaas.sales.common.application.SalesMapper;
import com.storesaas.sales.common.domain.SalesErrorCode;
import com.storesaas.sales.events.infrastructure.SalesEventPublisher;
import com.storesaas.sales.order.domain.SaleOrder;
import com.storesaas.sales.order.domain.SaleOrderLine;
import com.storesaas.sales.order.domain.SaleOrderRepository;
import com.storesaas.sales.order.domain.SaleOrderStatus;
import com.storesaas.sales.receipt.domain.Receipt;
import com.storesaas.sales.receipt.domain.ReceiptRepository;
import com.storesaas.sales.receipt.domain.ReceiptSequence;
import com.storesaas.sales.receipt.domain.ReceiptSequenceRepository;
import com.storesaas.sales.returns.domain.SalesReturn;
import com.storesaas.sales.returns.domain.SalesReturnLine;
import com.storesaas.sales.returns.domain.SalesReturnRepository;
import com.storesaas.sales.shift.domain.CashierShift;
import com.storesaas.sales.shift.domain.CashierShiftRepository;
import com.storesaas.sales.shift.domain.ShiftStatus;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Service
public class SalesService {

    private final CashierShiftRepository shiftRepository;
    private final SaleOrderRepository orderRepository;
    private final ReceiptSequenceRepository sequenceRepository;
    private final ReceiptRepository receiptRepository;
    private final SalesReturnRepository returnRepository;
    private final SalesIntegrationGateway integrationGateway;
    private final SalesMapper mapper;
    private final SalesEventPublisher eventPublisher;

    public SalesService(
            CashierShiftRepository shiftRepository,
            SaleOrderRepository orderRepository,
            ReceiptSequenceRepository sequenceRepository,
            ReceiptRepository receiptRepository,
            SalesReturnRepository returnRepository,
            SalesIntegrationGateway integrationGateway,
            SalesMapper mapper,
            SalesEventPublisher eventPublisher) {
        this.shiftRepository = shiftRepository;
        this.orderRepository = orderRepository;
        this.sequenceRepository = sequenceRepository;
        this.receiptRepository = receiptRepository;
        this.returnRepository = returnRepository;
        this.integrationGateway = integrationGateway;
        this.mapper = mapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public ShiftDto openShift(OpenShiftRequest request) {
        String cashierUserId = currentCashierId();
        shiftRepository.findFirstByBranchIdAndCashierUserIdAndStatus(
                request.branchId(), cashierUserId, ShiftStatus.OPEN)
                .ifPresent(s -> {
                    throw new BusinessException(SalesErrorCode.SHIFT_ALREADY_OPEN);
                });

        BigDecimal rate = request.exchangeRate() != null && request.exchangeRate().compareTo(BigDecimal.ZERO) > 0
                ? request.exchangeRate()
                : new BigDecimal("4050");
        BigDecimal usdDeposit = request.openingCashUsd();
        BigDecimal khrDeposit = request.openingCashKhr();
        BigDecimal totalOpeningUsd;

        if (usdDeposit != null || khrDeposit != null) {
            usdDeposit = usdDeposit != null ? usdDeposit : BigDecimal.ZERO;
            khrDeposit = khrDeposit != null ? khrDeposit : BigDecimal.ZERO;
            BigDecimal khrAsUsd = khrDeposit.divide(rate, 2, RoundingMode.HALF_UP);
            totalOpeningUsd = usdDeposit.add(khrAsUsd).setScale(2, RoundingMode.HALF_UP);
        } else if (request.openingCash() != null) {
            String reqCurrency = normalizeCurrency(request.currency());
            if ("KHR".equals(reqCurrency)) {
                usdDeposit = BigDecimal.ZERO;
                khrDeposit = request.openingCash();
                totalOpeningUsd = request.openingCash().divide(rate, 2, RoundingMode.HALF_UP);
            } else {
                usdDeposit = request.openingCash();
                khrDeposit = BigDecimal.ZERO;
                totalOpeningUsd = request.openingCash();
            }
        } else {
            usdDeposit = BigDecimal.ZERO;
            khrDeposit = BigDecimal.ZERO;
            totalOpeningUsd = BigDecimal.ZERO;
        }

        CashierShift shift = new CashierShift();
        shift.setBusinessId(TenantContext.requireBusinessId());
        shift.setBranchId(request.branchId());
        shift.setCashierUserId(cashierUserId);
        shift.setStatus(ShiftStatus.OPEN);
        shift.setCurrency(normalizeCurrency(request.currency()));
        shift.setOpeningCash(totalOpeningUsd);
        shift.setOpeningCashUsd(usdDeposit.setScale(2, RoundingMode.HALF_UP));
        shift.setOpeningCashKhr(khrDeposit.setScale(2, RoundingMode.HALF_UP));
        shift.setExpectedCash(totalOpeningUsd);
        shift.setOpenedAt(Instant.now());
        return mapper.toShiftDto(shiftRepository.save(shift));
    }

    @Transactional
    public ShiftDto closeShift(UUID shiftId, CloseShiftRequest request) {
        CashierShift shift = shiftRepository.findById(shiftId)
                .orElseThrow(() -> new BusinessException(SalesErrorCode.SHIFT_NOT_FOUND));
        shift.close(request.countedCash());
        return mapper.toShiftDto(shiftRepository.save(shift));
    }

    @Transactional(readOnly = true)
    public PageResponse<ShiftDto> listShifts(UUID branchId, PageRequestParams params) {
        return listShifts(branchId, false, params);
    }

    @Transactional(readOnly = true)
    public PageResponse<ShiftDto> listShifts(UUID branchId, boolean mineOnly, PageRequestParams params) {
        String cashierUserId = mineOnly ? currentCashierId() : null;
        Page<CashierShift> page = shiftRepository.search(branchId, cashierUserId, PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, mapper::toShiftDto);
    }

    @Transactional(readOnly = true)
    public ShiftDto getCurrentOpenShift(UUID branchId) {
        String cashierUserId = currentCashierId();
        var shift = branchId != null
                ? shiftRepository.findFirstByBranchIdAndCashierUserIdAndStatus(branchId, cashierUserId, ShiftStatus.OPEN)
                : shiftRepository.findFirstByCashierUserIdAndStatusOrderByOpenedAtDesc(cashierUserId, ShiftStatus.OPEN);
        return shift.map(mapper::toShiftDto).orElse(null);
    }

    @Transactional
    public SaleOrderDto createSaleOrder(CreateSaleOrderRequest request) {
        String cashierUserId = currentCashierId();
        CashierShift openShift = shiftRepository.findFirstByBranchIdAndCashierUserIdAndStatus(
                request.branchId(), cashierUserId, ShiftStatus.OPEN)
                .orElseThrow(() -> new BusinessException(SalesErrorCode.SHIFT_REQUIRED));

        String currency = normalizeCurrency(request.currency());
        SaleOrder order = new SaleOrder();
        order.setBusinessId(TenantContext.requireBusinessId());
        order.setSaleNumber("SO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        order.setShiftId(openShift.getId());
        order.setBranchId(request.branchId());
        order.setLocationId(request.locationId());
        order.setCashierUserId(cashierUserId);
        order.setCustomerId(request.customerId());
        order.setCurrency(currency);
        order.setPaymentMethod(request.paymentMethod().trim().toUpperCase(Locale.ROOT));
        order.setStatus(SaleOrderStatus.DRAFT);

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal lineDiscounts = BigDecimal.ZERO;
        for (SaleLineInput input : request.lines()) {
            var pricing = integrationGateway.resolveProductPricing(
                    input.productId(),
                    input.variantId(),
                    currency,
                    input.fallbackUnitPrice(),
                    input.fallbackUnitCost(),
                    input.fallbackProductName());
            BigDecimal lineDiscount = input.lineDiscount() == null ? BigDecimal.ZERO : input.lineDiscount();
            BigDecimal gross = pricing.unitPrice().multiply(input.qty()).setScale(2, RoundingMode.HALF_UP);
            BigDecimal net = gross.subtract(lineDiscount).max(BigDecimal.ZERO);

            SaleOrderLine line = new SaleOrderLine();
            line.setProductId(input.productId());
            line.setVariantId(input.variantId());
            line.setProductName(pricing.productName());
            line.setQty(input.qty());
            line.setUnitPrice(pricing.unitPrice());
            line.setUnitCost(pricing.unitCost());
            line.setLineDiscount(lineDiscount);
            line.setLineTotal(net);
            order.addLine(line);

            subtotal = subtotal.add(gross);
            lineDiscounts = lineDiscounts.add(lineDiscount);
        }

        BigDecimal orderDiscount = request.orderDiscountAmount() == null ? BigDecimal.ZERO : request.orderDiscountAmount();
        BigDecimal tax = request.taxAmount() == null ? BigDecimal.ZERO : request.taxAmount();
        BigDecimal total = subtotal.subtract(lineDiscounts).subtract(orderDiscount).add(tax).max(BigDecimal.ZERO);

        order.setSubtotalAmount(subtotal);
        order.setLineDiscountTotal(lineDiscounts);
        order.setOrderDiscountAmount(orderDiscount);
        order.setTaxAmount(tax);
        order.setTotalAmount(total);

        SaleOrder persisted = orderRepository.saveAndFlush(order);
        UUID paymentId = integrationGateway.initiatePayment(
                persisted.getId(),
                persisted.getPaymentMethod(),
                persisted.getTotalAmount(),
                persisted.getCurrency());
        persisted.markPendingPayment(paymentId);
        return mapper.toOrderDto(orderRepository.save(persisted));
    }

    @Transactional
    public SaleOrderDto completeSaleFromPayment(UUID saleOrderId, UUID paymentId) {
        SaleOrder order = requireOrder(saleOrderId);
        if (order.getStatus() == SaleOrderStatus.COMPLETED) {
            return mapper.toOrderDto(order);
        }
        if (order.getPaymentId() == null) {
            order.setPaymentId(paymentId);
        }

        String receiptNumber = allocateNextReceiptNumber(order.getBusinessId(), order.getBranchId());
        order.markCompleted(receiptNumber);
        SaleOrder savedOrder = orderRepository.save(order);

        Receipt receipt = new Receipt();
        receipt.setBusinessId(savedOrder.getBusinessId());
        receipt.setSaleOrderId(savedOrder.getId());
        receipt.setBranchId(savedOrder.getBranchId());
        receipt.setReceiptNumber(receiptNumber);
        receipt.setPrintablePayload(buildPrintablePayload(savedOrder, receiptNumber));
        receipt.setIssuedAt(Instant.now());
        receiptRepository.save(receipt);

        if ("CASH".equalsIgnoreCase(savedOrder.getPaymentMethod())) {
            shiftRepository.findById(savedOrder.getShiftId()).ifPresent(shift -> {
                shift.addCashSale(savedOrder.getTotalAmount());
                shiftRepository.save(shift);
            });
        }

        eventPublisher.publishSaleCompleted(savedOrder);
        return mapper.toOrderDto(savedOrder);
    }

    @Transactional
    public void cancelSaleFromFailedPayment(UUID saleOrderId) {
        SaleOrder order = requireOrder(saleOrderId);
        if (order.getStatus() == SaleOrderStatus.PENDING_PAYMENT || order.getStatus() == SaleOrderStatus.DRAFT) {
            order.cancel();
            orderRepository.save(order);
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<SaleOrderDto> listOrders(SaleOrderStatus status, UUID branchId, PageRequestParams params) {
        return listOrders(status, branchId, null, null, null, false, params);
    }

    @Transactional(readOnly = true)
    public PageResponse<SaleOrderDto> listOrders(
            SaleOrderStatus status,
            UUID branchId,
            UUID shiftId,
            UUID productId,
            String invoiceNumber,
            boolean mineOnly,
            PageRequestParams params) {
        String cashierUserId = mineOnly ? currentCashierId() : null;
        boolean filterInvoice = invoiceNumber != null && !invoiceNumber.isBlank();
        String invoicePattern = filterInvoice ? "%" + invoiceNumber.trim().toLowerCase(Locale.ROOT) + "%" : "";
        Page<SaleOrder> page = orderRepository.search(
                status, branchId, shiftId, cashierUserId, productId, filterInvoice, invoicePattern,
                PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, mapper::toOrderDto);
    }

    @Transactional(readOnly = true)
    public SaleOrderDto getOrder(UUID id) {
        return mapper.toOrderDto(requireOrder(id));
    }

    @Transactional(readOnly = true)
    public ReceiptDto getReceiptByOrderId(UUID saleOrderId) {
        Receipt receipt = receiptRepository.findBySaleOrderId(saleOrderId)
                .orElseThrow(() -> new BusinessException(SalesErrorCode.RECEIPT_NOT_FOUND));
        return mapper.toReceiptDto(receipt);
    }

    @Transactional(readOnly = true)
    public ReceiptDto getReceiptByNumber(String receiptNumber) {
        Receipt receipt = receiptRepository.findByReceiptNumberIgnoreCase(receiptNumber.trim())
                .orElseThrow(() -> new BusinessException(SalesErrorCode.RECEIPT_NOT_FOUND));
        return mapper.toReceiptDto(receipt);
    }

    @Transactional
    public SalesReturnDto createSalesReturn(CreateSalesReturnRequest request) {
        SaleOrder originalSale = requireOrder(request.saleOrderId());
        if (originalSale.getStatus() != SaleOrderStatus.COMPLETED) {
            throw new BusinessException(
                    SalesErrorCode.INVALID_ORDER_STATE,
                    "Returns require a COMPLETED sale order");
        }

        SalesReturn salesReturn = new SalesReturn();
        salesReturn.setBusinessId(originalSale.getBusinessId());
        salesReturn.setReturnNumber("SR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        salesReturn.setSaleOrderId(originalSale.getId());
        salesReturn.setBranchId(originalSale.getBranchId());
        salesReturn.setLocationId(request.locationId() != null ? request.locationId() : originalSale.getLocationId());
        salesReturn.setReason(request.reason() == null ? null : request.reason().trim());
        salesReturn.setCurrency(originalSale.getCurrency());
        salesReturn.setStatus("CONFIRMED");
        salesReturn.setConfirmedAt(Instant.now());

        BigDecimal refundTotal = BigDecimal.ZERO;
        for (ReturnLineInput input : request.lines()) {
            SaleOrderLine origLine = originalSale.getLines().stream()
                    .filter(l -> Objects.equals(l.getProductId(), input.productId())
                            && Objects.equals(l.getVariantId(), input.variantId()))
                    .findFirst()
                    .orElseThrow(() -> new BusinessException(
                            SalesErrorCode.INVALID_ORDER_STATE,
                            "Product " + input.productId() + " was not sold on " + originalSale.getSaleNumber()));

            SalesReturnLine retLine = new SalesReturnLine();
            retLine.setProductId(input.productId());
            retLine.setVariantId(input.variantId());
            retLine.setQtyReturned(input.qtyReturned());
            retLine.setUnitPrice(origLine.getUnitPrice());
            retLine.setUnitCost(origLine.getUnitCost());
            BigDecimal lineTotal = origLine.getUnitPrice().multiply(input.qtyReturned()).setScale(2, RoundingMode.HALF_UP);
            retLine.setLineTotal(lineTotal);
            salesReturn.addLine(retLine);
            refundTotal = refundTotal.add(lineTotal);
        }
        salesReturn.setRefundTotal(refundTotal);

        SalesReturn saved = returnRepository.save(salesReturn);
        eventPublisher.publishReturnCreated(saved);
        return mapper.toReturnDto(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<SalesReturnDto> listReturns(UUID saleOrderId, PageRequestParams params) {
        Page<SalesReturn> page = returnRepository.search(saleOrderId, PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, mapper::toReturnDto);
    }

    private String allocateNextReceiptNumber(String businessId, UUID branchId) {
        ReceiptSequence sequence = sequenceRepository.findByBranchIdForUpdate(branchId)
                .orElseGet(() -> {
                    ReceiptSequence seq = new ReceiptSequence();
                    seq.setBusinessId(businessId);
                    seq.setBranchId(branchId);
                    seq.setLastSequence(0);
                    return sequenceRepository.saveAndFlush(seq);
                });
        long next = sequence.nextNumber();
        sequenceRepository.save(sequence);
        String branchTag = branchId.toString().substring(0, 4).toUpperCase(Locale.ROOT);
        return "RCP-" + branchTag + "-" + String.format("%06d", next);
    }

    private String buildPrintablePayload(SaleOrder order, String receiptNumber) {
        StringBuilder sb = new StringBuilder();
        Instant issuedAt = order.getCompletedAt() != null ? order.getCompletedAt() : Instant.now();
        sb.append("RECEIPT ").append(receiptNumber).append("\n");
        sb.append("SALE ").append(order.getSaleNumber()).append("\n");
        sb.append("DATE ").append(issuedAt).append("\n");
        if (order.getShiftId() != null) {
            sb.append("SHIFT ").append(order.getShiftId()).append("\n");
        }
        sb.append("METHOD ").append(order.getPaymentMethod()).append("\n");
        for (SaleOrderLine l : order.getLines()) {
            sb.append(l.getProductName()).append(" x").append(l.getQty())
                    .append(" = ").append(l.getLineTotal()).append(" ").append(order.getCurrency()).append("\n");
        }
        sb.append("TOTAL: ").append(order.getTotalAmount()).append(" ").append(order.getCurrency());
        return sb.toString();
    }

    private SaleOrder requireOrder(UUID id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new BusinessException(SalesErrorCode.ORDER_NOT_FOUND));
    }

    private String currentCashierId() {
        return CurrentUserProvider.getCurrentUser()
                .map(u -> u.userId() != null ? u.userId() : "cashier")
                .orElse("cashier");
    }

    private String normalizeCurrency(String currency) {
        return (currency == null || currency.isBlank()) ? "USD" : currency.trim().toUpperCase(Locale.ROOT);
    }
}
