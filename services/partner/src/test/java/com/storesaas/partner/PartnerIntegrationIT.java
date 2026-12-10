package com.storesaas.partner;

import com.storesaas.partner.customer.api.CustomerDtos.QuickCreateCustomerRequest;
import com.storesaas.partner.customer.application.CustomerService;
import com.storesaas.partner.supplier.api.SupplierDtos.SaveSupplierRequest;
import com.storesaas.partner.supplier.application.SupplierService;
import com.storesaas.platform.common.context.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

class PartnerIntegrationIT extends AbstractIntegrationTest {

    @Autowired
    private SupplierService supplierService;

    @Autowired
    private CustomerService customerService;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void runsFlywayMigrationsAndPersistsSuppliersAndCustomersPerTenant() {
        assertThat(postgres.isRunning()).isTrue();
        assertThat(kafka.isRunning()).isTrue();

        try (var _ = TenantContext.openScope("biz-part-pg-1")) {
            var supplier = supplierService.create(new SaveSupplierRequest(
                    "SUP-PG-1", "Cambodia Beverage", "+85512000111", null, null, null, null));
            var customer = customerService.quickCreate(new QuickCreateCustomerRequest("Walk-In PG", "+85512999000", null));
            assertThat(supplier.id()).isNotNull();
            assertThat(customer.id()).isNotNull();
        }
    }
}
