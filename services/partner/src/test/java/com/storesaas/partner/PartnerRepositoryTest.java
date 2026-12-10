package com.storesaas.partner;

import com.storesaas.partner.customer.domain.Customer;
import com.storesaas.partner.customer.domain.CustomerRepository;
import com.storesaas.partner.supplier.domain.Supplier;
import com.storesaas.partner.supplier.domain.SupplierRepository;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.database.PlatformDatabaseAutoConfiguration;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(PlatformDatabaseAutoConfiguration.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:partner_repo_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false"
})
class PartnerRepositoryTest {

    @Autowired
    private SupplierRepository supplierRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private EntityManager entityManager;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void isolatesSuppliersAndCustomersByBusinessIdIncludingFindById() {
        UUID biz1SupplierId;
        UUID biz1CustomerId;
        try (var _ = TenantContext.openScope("biz-part-1")) {
            Supplier s = new Supplier();
            s.setCode("SUP-1");
            s.setName("Supplier One");
            biz1SupplierId = supplierRepository.saveAndFlush(s).getId();

            Customer c = new Customer();
            c.setCode("CUST-1");
            c.setName("Customer One");
            biz1CustomerId = customerRepository.saveAndFlush(c).getId();
        }

        try (var _ = TenantContext.openScope("biz-part-2")) {
            Supplier s2 = new Supplier();
            s2.setCode("SUP-1");
            s2.setName("Supplier Two");
            supplierRepository.saveAndFlush(s2);

            entityManager.clear();

            assertThat(supplierRepository.findById(biz1SupplierId)).isEmpty();
            assertThat(supplierRepository.existsById(biz1SupplierId)).isFalse();
            assertThat(customerRepository.findById(biz1CustomerId)).isEmpty();
            assertThat(supplierRepository.findAll()).extracting(Supplier::getName).containsExactly("Supplier Two");
        }
    }
}
