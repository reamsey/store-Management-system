package com.storesaas.purchase.clients.infrastructure;

import com.storesaas.platform.client.PlatformClientFactory;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.purchase.common.domain.PurchaseErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import java.util.Collection;
import java.util.UUID;

/**
 * Synchronous supplier and product validation through {@link PlatformClientFactory} with safe fallback errors.
 */
@Component
public class ProcurementReferenceValidator {

    private final PartnerHttpClient partnerClient;
    private final ProductHttpClient productClient;
    private final boolean validateRemote;

    public ProcurementReferenceValidator(
            PlatformClientFactory clientFactory,
            @Value("${purchase.clients.partner-service-id:partner}") String partnerServiceId,
            @Value("${purchase.clients.product-service-id:product-service}") String productServiceId,
            @Value("${purchase.clients.validate-remote:true}") boolean validateRemote) {
        this.partnerClient = clientFactory.createClient(partnerServiceId, PartnerHttpClient.class);
        this.productClient = clientFactory.createClient(productServiceId, ProductHttpClient.class);
        this.validateRemote = validateRemote;
    }

    public void validateSupplier(UUID supplierId) {
        if (!validateRemote) {
            return;
        }
        try {
            var response = partnerClient.getSupplier(supplierId);
            if (response == null || response.data() == null || !"ACTIVE".equalsIgnoreCase(response.data().status())) {
                throw new BusinessException(
                        PurchaseErrorCode.SUPPLIER_VALIDATION_FAILED,
                        "Supplier is missing or inactive: " + supplierId);
            }
        } catch (BusinessException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new BusinessException(
                    PurchaseErrorCode.REMOTE_SERVICE_UNAVAILABLE,
                    "Partner service unavailable while validating supplier " + supplierId + ": " + ex.getMessage());
        }
    }

    public void validateProducts(Collection<UUID> productIds) {
        if (!validateRemote) {
            return;
        }
        for (UUID productId : productIds.stream().distinct().toList()) {
            try {
                var response = productClient.getProduct(productId);
                if (response == null || response.data() == null || !response.data().active()) {
                    throw new BusinessException(
                            PurchaseErrorCode.PRODUCT_VALIDATION_FAILED,
                            "Product is missing or inactive: " + productId);
                }
            } catch (BusinessException ex) {
                throw ex;
            } catch (RestClientException ex) {
                throw new BusinessException(
                        PurchaseErrorCode.REMOTE_SERVICE_UNAVAILABLE,
                        "Product service unavailable while validating product " + productId + ": " + ex.getMessage());
            }
        }
    }
}
