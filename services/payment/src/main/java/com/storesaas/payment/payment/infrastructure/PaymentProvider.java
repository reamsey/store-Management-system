package com.storesaas.payment.payment.infrastructure;

import com.storesaas.payment.payment.domain.Payment;
import com.storesaas.payment.payment.domain.PaymentMethod;

/**
 * Payment provider abstraction (implemented by {@link MockKhqrProvider} for KHQR).
 */
public interface PaymentProvider {

    boolean supports(PaymentMethod method);

    String generateQrPayload(Payment payment);
}
