package com.storesaas.payment.payment.infrastructure;

import com.storesaas.payment.payment.domain.Payment;
import com.storesaas.payment.payment.domain.PaymentMethod;
import org.springframework.stereotype.Component;

/**
 * Simulated Bakong KHQR provider generating EMVCo-formatted QR payloads for local POS testing.
 */
@Component
public class MockKhqrProvider implements PaymentProvider {

    @Override
    public boolean supports(PaymentMethod method) {
        return method == PaymentMethod.KHQR;
    }

    @Override
    public String generateQrPayload(Payment payment) {
        String merchantTag = "KHQR|BIZ=" + payment.getBusinessId();
        String txRef = "REF=" + payment.getPaymentNumber();
        String amountTag = "AMT=" + payment.getAmount() + payment.getCurrency();
        return "0002010102122937|" + merchantTag + "|" + txRef + "|" + amountTag + "|6304MOCK";
    }
}
