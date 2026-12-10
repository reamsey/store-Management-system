package com.storesaas.referencedata.exchangerate.application;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import com.storesaas.referencedata.common.application.PaginationSupport;
import com.storesaas.referencedata.common.domain.ReferenceDataErrorCode;
import com.storesaas.referencedata.common.infrastructure.RedisCacheConfig;
import com.storesaas.referencedata.exchangerate.api.ExchangeRateDtos.CreateExchangeRateRequest;
import com.storesaas.referencedata.exchangerate.api.ExchangeRateDtos.ExchangeRateResponse;
import com.storesaas.referencedata.exchangerate.api.ExchangeRateDtos.UpdateExchangeRateRequest;
import com.storesaas.referencedata.exchangerate.domain.ExchangeRate;
import com.storesaas.referencedata.exchangerate.domain.ExchangeRateRepository;
import com.storesaas.referencedata.exchangerate.infrastructure.ExchangeRateEventPublisher;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.UUID;

@Service
public class ExchangeRateService {

    private final ExchangeRateRepository exchangeRateRepository;
    private final ExchangeRateMapper exchangeRateMapper;
    private final ExchangeRateCacheReader cacheReader;
    private final ExchangeRateEventPublisher eventPublisher;

    public ExchangeRateService(
            ExchangeRateRepository exchangeRateRepository,
            ExchangeRateMapper exchangeRateMapper,
            ExchangeRateCacheReader cacheReader,
            ExchangeRateEventPublisher eventPublisher) {
        this.exchangeRateRepository = exchangeRateRepository;
        this.exchangeRateMapper = exchangeRateMapper;
        this.cacheReader = cacheReader;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    @CacheEvict(cacheNames = RedisCacheConfig.CACHE_EXCHANGE_RATES, allEntries = true)
    public ExchangeRateResponse create(CreateExchangeRateRequest request) {
        String from = normalizeCurrency(request.fromCurrency());
        String to = normalizeCurrency(request.toCurrency());
        validatePair(from, to);

        if (exchangeRateRepository.existsByFromCurrencyIgnoreCaseAndToCurrencyIgnoreCaseAndEffectiveDate(
                from, to, request.effectiveDate())) {
            throw new BusinessException(ReferenceDataErrorCode.EXCHANGE_RATE_EXISTS);
        }

        ExchangeRate entity = new ExchangeRate();
        entity.setFromCurrency(from);
        entity.setToCurrency(to);
        entity.setRate(request.rate());
        entity.setEffectiveDate(request.effectiveDate());
        entity.setActive(request.active() == null || request.active());

        ExchangeRate saved = exchangeRateRepository.save(entity);
        eventPublisher.publishChanged(saved);
        return exchangeRateMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public ExchangeRateResponse getById(UUID id) {
        return exchangeRateMapper.toResponse(findEntity(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<ExchangeRateResponse> list(
            String fromCurrency,
            String toCurrency,
            PageRequestParams params) {
        Pageable pageable = PaginationSupport.toPageable(params, "effectiveDate");
        Page<ExchangeRate> page = (fromCurrency != null && !fromCurrency.isBlank()
                && toCurrency != null && !toCurrency.isBlank())
                ? exchangeRateRepository.findByFromCurrencyIgnoreCaseAndToCurrencyIgnoreCase(
                        normalizeCurrency(fromCurrency), normalizeCurrency(toCurrency), pageable)
                : exchangeRateRepository.findAll(pageable);
        return PaginationSupport.toPageResponse(page, exchangeRateMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public ExchangeRateResponse getLatest(String fromCurrency, String toCurrency, LocalDate asOfDate) {
        String from = normalizeCurrency(fromCurrency);
        String to = normalizeCurrency(toCurrency);
        validatePair(from, to);
        LocalDate effectiveAsOf = asOfDate != null ? asOfDate : LocalDate.now(ZoneOffset.UTC);
        return cacheReader.getLatest(TenantContext.requireBusinessId(), from, to, effectiveAsOf);
    }

    @Transactional
    @CacheEvict(cacheNames = RedisCacheConfig.CACHE_EXCHANGE_RATES, allEntries = true)
    public ExchangeRateResponse update(UUID id, UpdateExchangeRateRequest request) {
        ExchangeRate entity = findEntity(id);
        String from = normalizeCurrency(request.fromCurrency());
        String to = normalizeCurrency(request.toCurrency());
        validatePair(from, to);

        if (exchangeRateRepository.existsByFromCurrencyIgnoreCaseAndToCurrencyIgnoreCaseAndEffectiveDateAndIdNot(
                from, to, request.effectiveDate(), id)) {
            throw new BusinessException(ReferenceDataErrorCode.EXCHANGE_RATE_EXISTS);
        }

        entity.setFromCurrency(from);
        entity.setToCurrency(to);
        entity.setRate(request.rate());
        entity.setEffectiveDate(request.effectiveDate());
        if (request.active() != null) {
            entity.setActive(request.active());
        }

        ExchangeRate saved = exchangeRateRepository.save(entity);
        eventPublisher.publishChanged(saved);
        return exchangeRateMapper.toResponse(saved);
    }

    @Transactional
    @CacheEvict(cacheNames = RedisCacheConfig.CACHE_EXCHANGE_RATES, allEntries = true)
    public void delete(UUID id) {
        ExchangeRate entity = findEntity(id);
        exchangeRateRepository.delete(entity);
    }

    private ExchangeRate findEntity(UUID id) {
        return exchangeRateRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ReferenceDataErrorCode.EXCHANGE_RATE_NOT_FOUND));
    }

    private static void validatePair(String from, String to) {
        if (from.equals(to)) {
            throw new BusinessException(ReferenceDataErrorCode.EXCHANGE_RATE_INVALID_PAIR);
        }
    }

    private static String normalizeCurrency(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }
}
