package com.storesaas.platform.database;

import com.storesaas.platform.common.context.TenantContext;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Table;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.TestPropertySource;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import(PlatformDatabaseAutoConfiguration.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:tenant_test_db;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
class TenantBaseEntityJpaTest {

    @Autowired
    private TestProductRepository repository;

    @Autowired
    private EntityManager entityManager;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void populatesAuditAndIsolatesQueriesByBusinessId() {
        try (var _ = TenantContext.openScope("biz-alpha")) {
            TestProduct alpha = new TestProduct("Coffee");
            TestProduct saved = repository.saveAndFlush(alpha);
            assertThat(saved.getId()).isNotNull();
            assertThat(saved.getBusinessId()).isEqualTo("biz-alpha");
            assertThat(saved.getCreatedAt()).isNotNull();
            assertThat(saved.getUpdatedAt()).isNotNull();
            assertThat(saved.getCreatedBy()).isEqualTo("system");
            assertThat(saved.getVersion()).isZero();
        }

        try (var _ = TenantContext.openScope("biz-beta")) {
            repository.saveAndFlush(new TestProduct("Tea"));
        }

        entityManager.clear();

        try (var _ = TenantContext.openScope("biz-alpha")) {
            List<TestProduct> alphaRows = repository.findAll();
            assertThat(alphaRows)
                    .extracting(TestProduct::getName)
                    .containsExactly("Coffee");
        }

        try (var _ = TenantContext.openScope("biz-beta")) {
            List<TestProduct> betaRows = repository.findAll();
            assertThat(betaRows)
                    .extracting(TestProduct::getName)
                    .containsExactly("Tea");
        }
    }

    @Test
    void failsToPersistTenantEntityWithoutTenantContext() {
        assertThatThrownBy(() -> repository.saveAndFlush(new TestProduct("Orphan")))
                .hasRootCauseInstanceOf(IllegalStateException.class)
                .hasMessageContaining("business_id");
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @EntityScan(basePackageClasses = TestProduct.class)
    @EnableJpaRepositories(basePackageClasses = TestProductRepository.class, considerNestedRepositories = true)
    static class TestJpaConfig {
    }

    @Entity
    @Table(name = "test_products")
    static class TestProduct extends TenantBaseEntity {
        private String name;

        protected TestProduct() {
        }

        TestProduct(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }
    }

    interface TestProductRepository extends JpaRepository<TestProduct, UUID> {
    }
}
