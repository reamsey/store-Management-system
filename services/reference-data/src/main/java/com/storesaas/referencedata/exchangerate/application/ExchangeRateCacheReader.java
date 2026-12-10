package com.storesaas.referencedata.exchangerate.application;

import com.storesaas.platform.exception.BusinessException;
import com.storesaas.referencedata.common.domain.ReferenceDataErrorCode;
import com.storesaas.referencedata.common.infrastructure.RedisCacheConfig;
import com.storesaas.referencedata.exchangerate.api.ExchangeRateDtos.ExchangeRateResponse;
import com.storesaas.referencedata.exchangerate.domain.ExchangeRate;
import com.storesaas.referencedata.exchangerate.domain.ExchangeRateRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * Cache-backed reader for latest active tenant-scoped exchange rate lookups.
 */
@Service
public class ExchangeRateCacheReader {

    private final ExchangeRateRepository exchangeRateRepository;
    private final ExchangeRateMapper exchangeRateMapper;

    public ExchangeRateCacheReader(
            ExchangeRateRepository exchangeRateRepository,
            ExchangeRateMapper exchangeRateMapper) {
        this.exchangeRateRepository = exchangeRateRepository;
        this.exchangeRateMapper = exchangeRateMapper;
    }

    @Transactional(readOnly = true)
    @Cacheable(
            cacheNames = RedisCacheConfig.CACHE_EXCHANGE_RATES,
            key = "#businessId + ':' + #fromCurrency + ':' + #toCurrency + ':' + #asOfDate")
    public ExchangeRateResponse getLatest(
            String businessId,
            String fromCurrency,
            String toCurrency,
            LocalDate asOfDate) {
        ExchangeRate rate = exchangeRateRepository
                .findTopByFromCurrencyIgnoreCaseAndToCurrencyIgnoreCaseAndActiveTrueAndEffectiveDateLessThanEqualOrderByEffectiveDateDescCreatedAtDesc(
                        fromCurrency, toCurrency, asOfDate)
                .orElseThrow(() -> new BusinessException(
                        ReferenceDataErrorCode.EXCHANGE_RATE_NOT_FOUND,
                        "No active exchange rate found for " + fromCurrency + " -> " + toCurrency));
        return exchangeRateMapper.toResponse(rate);
    }
}
