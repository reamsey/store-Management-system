package com.storesaas.referencedata;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.referencedata.currency.domain.Currency;
import com.storesaas.referencedata.currency.domain.CurrencyRepository;
import com.storesaas.referencedata.exchangerate.domain.ExchangeRate;
import com.storesaas.referencedata.exchangerate.domain.ExchangeRateRepository;
import com.storesaas.referencedata.paymentmethod.domain.PaymentMethod;
import com.storesaas.referencedata.paymentmethod.domain.PaymentMethodRepository;
import com.storesaas.referencedata.producttype.domain.ProductType;
import com.storesaas.referencedata.producttype.domain.ProductTypeRepository;
import com.storesaas.referencedata.status.domain.StatusRepository;
import com.storesaas.referencedata.unit.domain.Unit;
import com.storesaas.referencedata.unit.domain.UnitRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReferenceDataIntegrationIT extends AbstractIntegrationTest {

    @Autowired
    private CurrencyRepository currencyRepository;

    @Autowired
    private UnitRepository unitRepository;

    @Autowired
    private ProductTypeRepository productTypeRepository;

    @Autowired
    private PaymentMethodRepository paymentMethodRepository;

    @Autowired
    private StatusRepository statusRepository;

    @Autowired
    private ExchangeRateRepository exchangeRateRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void seedsCambodiaReferenceDataAndIsolatesExchangeRatesByBusinessId() {
        assertThat(postgres.isRunning()).isTrue();
        assertThat(kafka.isRunning()).isTrue();

        assertThat(currencyRepository.findAllByOrderByCodeAsc())
                .extracting(Currency::getCode)
                .contains("USD", "KHR");
        assertThat(unitRepository.findAllByOrderByCodeAsc())
                .extracting(Unit::getCode)
                .contains("PCS", "BOX", "KG", "G", "L", "ML", "CAN", "BOTTLE", "PACK", "BAG", "CUP", "DOZEN", "TRAY", "CARTON");
        assertThat(productTypeRepository.findAllByOrderByCodeAsc())
                .extracting(ProductType::getCode)
                .contains("PHYSICAL", "SERVICE", "COMBO");
        assertThat(paymentMethodRepository.findAllByOrderByCodeAsc())
                .extracting(PaymentMethod::getCode)
                .contains("CASH", "KHQR", "BANK_TRANSFER");
        assertThat(statusRepository.findByDomainIgnoreCaseOrderBySortOrderAscCodeAsc("SALE_ORDER"))
                .hasSize(4);

        UUID biz1RateId = transactionTemplate.execute(status -> {
            try (var _ = TenantContext.openScope("biz-ref-pg-1")) {
                ExchangeRate rate = new ExchangeRate();
                rate.setFromCurrency("USD");
                rate.setToCurrency("KHR");
                rate.setRate(new BigDecimal("4105.000000"));
                rate.setEffectiveDate(LocalDate.of(2026, 12, 9));
                return exchangeRateRepository.saveAndFlush(rate).getId();
            }
        });

        assertThatThrownBy(() -> transactionTemplate.execute(status -> {
            try (var _ = TenantContext.openScope("biz-ref-pg-1")) {
                ExchangeRate dup = new ExchangeRate();
                dup.setFromCurrency("USD");
                dup.setToCurrency("KHR");
                dup.setRate(new BigDecimal("4110.000000"));
                dup.setEffectiveDate(LocalDate.of(2026, 12, 9));
                exchangeRateRepository.saveAndFlush(dup);
                return null;
            }
        })).isInstanceOf(DataIntegrityViolationException.class);

        transactionTemplate.execute(status -> {
            try (var _ = TenantContext.openScope("biz-ref-pg-2")) {
                assertThat(exchangeRateRepository.findAll()).isEmpty();
                assertThat(exchangeRateRepository.findById(biz1RateId)).isEmpty();
                assertThat(exchangeRateRepository.existsById(biz1RateId)).isFalse();

                ExchangeRate rate = new ExchangeRate();
                rate.setFromCurrency("USD");
                rate.setToCurrency("KHR");
                rate.setRate(new BigDecimal("4090.000000"));
                rate.setEffectiveDate(LocalDate.of(2026, 12, 9));
                exchangeRateRepository.saveAndFlush(rate);
                return null;
            }
        });
    }
}
