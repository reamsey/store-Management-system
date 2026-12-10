package com.storesaas.sales.clients.infrastructure;

import com.storesaas.platform.web.ApiResponse;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.PostExchange;

import java.math.BigDecimal;
import java.util.UUID;

public interface PaymentServiceHttpClient {

    record InitiatePaymentBody(
            String idempotencyKey,
            String method,
            String direction,
            String referenceType,
            UUID referenceId,
            BigDecimal amount,
            String currency) {
    }

    record PaymentResponseInfo(UUID id, String paymentNumber, String status) {
    }

    @PostExchange("/v1/payments")
    ApiResponse<PaymentResponseInfo> createPayment(@RequestBody InitiatePaymentBody body);
}
