package com.storesaas.sales.clients.infrastructure;

import com.storesaas.platform.client.PlatformClientFactory;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.sales.common.domain.SalesErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Synchronous Product pricing lookup and Payment creation client via {@link PlatformClientFactory}.
 */
@Component
public class SalesIntegrationGateway {

    public record ResolvedPricing(String productName, BigDecimal unitPrice, BigDecimal unitCost) {
    }

    private final ProductServiceHttpClient productClient;
    private final PaymentServiceHttpClient paymentClient;
    private final BusinessSettingsHttpClient businessSettingsClient;
    private final boolean remoteEnabled;

    public SalesIntegrationGateway(
            PlatformClientFactory clientFactory,
            @Value("${sales.clients.product-service-id:product-service}") String productServiceId,
            @Value("${sales.clients.payment-service-id:payment}") String paymentServiceId,
            @Value("${sales.clients.business-service-id:business}") String businessServiceId,
            @Value("${sales.clients.remote-enabled:true}") boolean remoteEnabled) {
        this.productClient = clientFactory.createClient(productServiceId, ProductServiceHttpClient.class);
        this.paymentClient = clientFactory.createClient(paymentServiceId, PaymentServiceHttpClient.class);
        this.businessSettingsClient = clientFactory.createClient(businessServiceId, BusinessSettingsHttpClient.class);
        this.remoteEnabled = remoteEnabled;
    }

    public boolean resolveAllowNegativeStock() {
        if (!remoteEnabled) {
            return false;
        }
        try {
            var response = businessSettingsClient.getCurrentSettings();
            return response != null && response.data() != null && response.data().allowNegativeStock();
        } catch (RestClientException ex) {
            return false;
        }
    }

    public ResolvedPricing resolveProductPricing(
            UUID productId,
            UUID variantId,
            String currency,
            BigDecimal fallbackPrice,
            BigDecimal fallbackCost,
            String fallbackName) {
        if (!remoteEnabled) {
            BigDecimal price = fallbackPrice != null ? fallbackPrice : BigDecimal.ZERO;
            BigDecimal cost = fallbackCost != null ? fallbackCost : BigDecimal.ZERO;
            String name = (fallbackName != null && !fallbackName.isBlank()) ? fallbackName : "Product-" + productId.toString().substring(0, 6);
            return new ResolvedPricing(name, price, cost);
        }
        try {
            var response = productClient.getProduct(productId);
            if (response == null || response.data() == null || !response.data().active()) {
                throw new BusinessException(SalesErrorCode.PRODUCT_PRICING_UNAVAILABLE, "Product inactive or missing: " + productId);
            }
            var product = response.data();
            var variant = product.variants().stream()
                    .filter(v -> variantId == null || variantId.equals(v.id()))
                    .findFirst()
                    .orElse(null);
            if (variant == null || variant.prices() == null || variant.prices().isEmpty()) {
                throw new BusinessException(SalesErrorCode.PRODUCT_PRICING_UNAVAILABLE, "No active price for product: " + productId);
            }
            var price = variant.prices().stream()
                    .filter(p -> p.active() && currency.equalsIgnoreCase(p.currency()))
                    .findFirst()
                    .or(() -> variant.prices().stream().filter(ProductServiceHttpClient.PriceInfo::active).findFirst())
                    .orElseThrow(() -> new BusinessException(SalesErrorCode.PRODUCT_PRICING_UNAVAILABLE));
            return new ResolvedPricing(product.name(), price.sellingPrice(), price.costPrice());
        } catch (BusinessException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new BusinessException(
                    SalesErrorCode.PRODUCT_PRICING_UNAVAILABLE,
                    "Product service unavailable: " + ex.getMessage());
        }
    }

    public UUID initiatePayment(
            UUID saleOrderId,
            String paymentMethod,
            BigDecimal amount,
            String currency) {
        if (!remoteEnabled) {
            return UUID.randomUUID();
        }
        try {
            var body = new PaymentServiceHttpClient.InitiatePaymentBody(
                    "sale-" + saleOrderId,
                    paymentMethod,
                    "IN",
                    "SALE",
                    saleOrderId,
                    amount,
                    currency);
            var response = paymentClient.createPayment(body);
            if (response == null || response.data() == null || response.data().id() == null) {
                throw new BusinessException(SalesErrorCode.PAYMENT_INITIATION_FAILED);
            }
            return response.data().id();
        } catch (BusinessException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new BusinessException(
                    SalesErrorCode.PAYMENT_INITIATION_FAILED,
                    "Payment service unavailable: " + ex.getMessage());
        }
    }
}
