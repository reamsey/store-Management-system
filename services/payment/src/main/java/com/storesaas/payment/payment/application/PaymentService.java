package com.storesaas.payment.payment.application;

import com.storesaas.payment.common.application.PaginationSupport;
import com.storesaas.payment.common.domain.PaymentErrorCode;
import com.storesaas.payment.events.infrastructure.PaymentEventPublisher;
import com.storesaas.payment.payment.api.PaymentDtos.ConfirmPaymentRequest;
import com.storesaas.payment.payment.api.PaymentDtos.CreatePaymentRequest;
import com.storesaas.payment.payment.api.PaymentDtos.CreateRefundRequest;
import com.storesaas.payment.payment.api.PaymentDtos.CreateSupplierPaymentRequest;
import com.storesaas.payment.payment.api.PaymentDtos.FailPaymentRequest;
import com.storesaas.payment.payment.api.PaymentDtos.PaymentDto;
import com.storesaas.payment.payment.api.PaymentDtos.RefundDto;
import com.storesaas.payment.payment.api.PaymentDtos.SupplierPaymentDto;
import com.storesaas.payment.payment.domain.Payment;
import com.storesaas.payment.payment.domain.PaymentDirection;
import com.storesaas.payment.payment.domain.PaymentMethod;
import com.storesaas.payment.payment.domain.PaymentRepository;
import com.storesaas.payment.payment.domain.PaymentStatus;
import com.storesaas.payment.payment.domain.Refund;
import com.storesaas.payment.payment.domain.RefundRepository;
import com.storesaas.payment.payment.domain.SupplierPayment;
import com.storesaas.payment.payment.domain.SupplierPaymentRepository;
import com.storesaas.payment.payment.infrastructure.PaymentProvider;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final SupplierPaymentRepository supplierPaymentRepository;
    private final List<PaymentProvider> providers;
    private final PaymentMapper mapper;
    private final PaymentEventPublisher eventPublisher;

    public PaymentService(
            PaymentRepository paymentRepository,
            RefundRepository refundRepository,
            SupplierPaymentRepository supplierPaymentRepository,
            List<PaymentProvider> providers,
            PaymentMapper mapper,
            PaymentEventPublisher eventPublisher) {
        this.paymentRepository = paymentRepository;
        this.refundRepository = refundRepository;
        this.supplierPaymentRepository = supplierPaymentRepository;
        this.providers = providers;
        this.mapper = mapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentDto> list(
            PaymentStatus status,
            PaymentMethod method,
            UUID referenceId,
            PageRequestParams params) {
        Page<Payment> page = paymentRepository.search(status, method, referenceId, PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, mapper::toPaymentDto);
    }

    @Transactional(readOnly = true)
    public PaymentDto get(UUID id) {
        return mapper.toPaymentDto(requirePayment(id));
    }

    @Transactional
    public PaymentDto createPayment(CreatePaymentRequest request) {
        String idempotencyKey = (request.idempotencyKey() != null && !request.idempotencyKey().isBlank())
                ? request.idempotencyKey().trim()
                : UUID.randomUUID().toString();

        var existing = paymentRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return mapper.toPaymentDto(existing.get());
        }

        Payment payment = new Payment();
        payment.setBusinessId(TenantContext.requireBusinessId());
        payment.setIdempotencyKey(idempotencyKey);
        payment.setPaymentNumber("PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        payment.setMethod(request.method());
        payment.setDirection(request.direction() == null ? PaymentDirection.IN : request.direction());
        payment.setReferenceType(request.referenceType().trim().toUpperCase(Locale.ROOT));
        payment.setReferenceId(request.referenceId());
        payment.setAmount(request.amount());
        payment.setRefundedAmount(BigDecimal.ZERO);
        payment.setCurrency(request.currency() == null || request.currency().isBlank()
                ? "USD" : request.currency().trim().toUpperCase(Locale.ROOT));
        payment.setExternalReference(request.externalReference() == null ? null : request.externalReference().trim());
        payment.setStatus(PaymentStatus.PENDING);

        if (request.method() == PaymentMethod.CASH) {
            payment.markCompleted(null);
        } else if (request.method() == PaymentMethod.BANK_TRANSFER
                && payment.getExternalReference() != null
                && !payment.getExternalReference().isBlank()) {
            payment.markCompleted(payment.getExternalReference());
        } else if (request.method() == PaymentMethod.KHQR) {
            providers.stream()
                    .filter(p -> p.supports(PaymentMethod.KHQR))
                    .findFirst()
                    .ifPresent(provider -> payment.setQrPayload(provider.generateQrPayload(payment)));
        }

        Payment saved = paymentRepository.save(payment);
        if (saved.getStatus() == PaymentStatus.COMPLETED) {
            eventPublisher.publishCompleted(saved);
        }
        return mapper.toPaymentDto(saved);
    }

    @Transactional
    public PaymentDto confirmPayment(UUID id, ConfirmPaymentRequest request) {
        Payment payment = requirePayment(id);
        payment.markCompleted(request == null ? null : request.externalReference());
        Payment saved = paymentRepository.save(payment);
        eventPublisher.publishCompleted(saved);
        return mapper.toPaymentDto(saved);
    }

    @Transactional
    public PaymentDto failPayment(UUID id, FailPaymentRequest request) {
        Payment payment = requirePayment(id);
        payment.markFailed(request.reason().trim());
        Payment saved = paymentRepository.save(payment);
        eventPublisher.publishFailed(saved);
        return mapper.toPaymentDto(saved);
    }

    @Transactional
    public RefundDto createRefund(UUID paymentId, CreateRefundRequest request) {
        Payment payment = requirePayment(paymentId);
        payment.applyRefund(request.amount());
        Payment savedPayment = paymentRepository.save(payment);

        Refund refund = new Refund();
        refund.setBusinessId(savedPayment.getBusinessId());
        refund.setPaymentId(savedPayment.getId());
        refund.setAmount(request.amount());
        refund.setCurrency(savedPayment.getCurrency());
        refund.setReason(request.reason().trim());
        refund.setStatus("COMPLETED");
        Refund savedRefund = refundRepository.save(refund);

        eventPublisher.publishRefundCompleted(savedPayment, savedRefund);
        return mapper.toRefundDto(savedRefund);
    }

    @Transactional
    public SupplierPaymentDto recordSupplierPayment(CreateSupplierPaymentRequest request) {
        PaymentDto outboundPayment = createPayment(new CreatePaymentRequest(
                request.idempotencyKey(),
                request.method(),
                PaymentDirection.OUT,
                "PURCHASE",
                request.purchaseOrderId(),
                request.amount(),
                request.currency(),
                request.referenceNumber()));

        SupplierPayment supplierPayment = new SupplierPayment();
        supplierPayment.setBusinessId(outboundPayment.businessId());
        supplierPayment.setPurchaseOrderId(request.purchaseOrderId());
        supplierPayment.setSupplierId(request.supplierId());
        supplierPayment.setPaymentId(outboundPayment.id());
        supplierPayment.setAmount(outboundPayment.amount());
        supplierPayment.setCurrency(outboundPayment.currency());
        supplierPayment.setMethod(outboundPayment.method());
        supplierPayment.setReferenceNumber(request.referenceNumber());
        supplierPayment.setPaidAt(Instant.now());
        return mapper.toSupplierPaymentDto(supplierPaymentRepository.save(supplierPayment));
    }

    @Transactional(readOnly = true)
    public PageResponse<SupplierPaymentDto> listSupplierPayments(UUID purchaseOrderId, PageRequestParams params) {
        Page<SupplierPayment> page = supplierPaymentRepository.search(purchaseOrderId, PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, mapper::toSupplierPaymentDto);
    }

    private Payment requirePayment(UUID id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new BusinessException(PaymentErrorCode.PAYMENT_NOT_FOUND));
    }
}
