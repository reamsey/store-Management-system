package com.storesaas.referencedata;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.database.PlatformDatabaseAutoConfiguration;
import com.storesaas.referencedata.exchangerate.domain.ExchangeRate;
import com.storesaas.referencedata.exchangerate.domain.ExchangeRateRepository;
import com.storesaas.referencedata.unit.domain.Unit;
import com.storesaas.referencedata.unit.domain.UnitRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(PlatformDatabaseAutoConfiguration.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:ref_data_repo_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cache.type=simple",
        "spring.cloud.config.enabled=false"
})
class ReferenceDataRepositoryTest {

    @Autowired
    private UnitRepository unitRepository;

    @Autowired
    private ExchangeRateRepository exchangeRateRepository;

    @Autowired
    private EntityManager entityManager;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void persistsGlobalUnitsAndIsolatesExchangeRatesByBusinessId() {
        Unit pcs = new Unit();
        pcs.setCode("PCS");
        pcs.setNameEn("Piece");
        pcs.setNameKm("ឯកតា");
        pcs.setConversionToBase(BigDecimal.ONE);
        unitRepository.saveAndFlush(pcs);

        UUID biz1RateId;
        try (var _ = TenantContext.openScope("biz-ref-h2-1")) {
            ExchangeRate rate1 = new ExchangeRate();
            rate1.setFromCurrency("USD");
            rate1.setToCurrency("KHR");
            rate1.setRate(new BigDecimal("4080.000000"));
            rate1.setEffectiveDate(LocalDate.of(2026, 12, 1));
            rate1 = exchangeRateRepository.saveAndFlush(rate1);
            biz1RateId = rate1.getId();

            ExchangeRate rate2 = new ExchangeRate();
            rate2.setFromCurrency("USD");
            rate2.setToCurrency("KHR");
            rate2.setRate(new BigDecimal("4120.000000"));
            rate2.setEffectiveDate(LocalDate.of(2026, 12, 8));
            exchangeRateRepository.saveAndFlush(rate2);
        }

        try (var _ = TenantContext.openScope("biz-ref-h2-2")) {
            ExchangeRate other = new ExchangeRate();
            other.setFromCurrency("USD");
            other.setToCurrency("KHR");
            other.setRate(new BigDecimal("4050.000000"));
            other.setEffectiveDate(LocalDate.of(2026, 12, 8));
            exchangeRateRepository.saveAndFlush(other);

            entityManager.clear();

            assertThat(exchangeRateRepository.findById(biz1RateId)).isEmpty();
            assertThat(exchangeRateRepository.existsById(biz1RateId)).isFalse();
            assertThat(exchangeRateRepository
                    .findTopByFromCurrencyIgnoreCaseAndToCurrencyIgnoreCaseAndActiveTrueAndEffectiveDateLessThanEqualOrderByEffectiveDateDescCreatedAtDesc(
                            "USD", "KHR", LocalDate.of(2026, 12, 9)))
                    .get()
                    .extracting(ExchangeRate::getRate)
                    .satisfies(r -> assertThat(r).isEqualByComparingTo("4050.000000"));
        }

        entityManager.clear();

        try (var _ = TenantContext.openScope("biz-ref-h2-1")) {
            assertThat(unitRepository.findByCodeIgnoreCase("pcs")).isPresent();
            assertThat(exchangeRateRepository.findById(biz1RateId)).isPresent();
            assertThat(exchangeRateRepository
                    .findTopByFromCurrencyIgnoreCaseAndToCurrencyIgnoreCaseAndActiveTrueAndEffectiveDateLessThanEqualOrderByEffectiveDateDescCreatedAtDesc(
                            "USD", "KHR", LocalDate.of(2026, 12, 9)))
                    .get()
                    .extracting(ExchangeRate::getRate)
                    .satisfies(r -> assertThat(r).isEqualByComparingTo("4120.000000"));
        }
    }
}
