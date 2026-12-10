package com.storesaas.referencedata.currency.application;

import com.storesaas.platform.exception.BusinessException;
import com.storesaas.referencedata.common.domain.ReferenceDataErrorCode;
import com.storesaas.referencedata.common.infrastructure.RedisCacheConfig;
import com.storesaas.referencedata.currency.api.CurrencyDtos.CreateCurrencyRequest;
import com.storesaas.referencedata.currency.api.CurrencyDtos.CurrencyResponse;
import com.storesaas.referencedata.currency.api.CurrencyDtos.UpdateCurrencyRequest;
import com.storesaas.referencedata.currency.domain.Currency;
import com.storesaas.referencedata.currency.domain.CurrencyRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class CurrencyService {

    private final CurrencyRepository currencyRepository;
    private final CurrencyMapper currencyMapper;

    public CurrencyService(CurrencyRepository currencyRepository, CurrencyMapper currencyMapper) {
        this.currencyRepository = currencyRepository;
        this.currencyMapper = currencyMapper;
    }

    @Transactional
    @CacheEvict(cacheNames = RedisCacheConfig.CACHE_CURRENCIES, allEntries = true)
    public CurrencyResponse create(CreateCurrencyRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (currencyRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException(ReferenceDataErrorCode.CURRENCY_CODE_EXISTS,
                    "Currency code already exists: " + code);
        }
        Currency entity = new Currency();
        entity.setCode(code);
        entity.setNameEn(request.nameEn().trim());
        entity.setNameKm(request.nameKm().trim());
        entity.setSymbol(request.symbol().trim());
        entity.setDecimals(request.decimals());
        entity.setActive(request.active() == null || request.active());
        return currencyMapper.toResponse(currencyRepository.save(entity));
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = RedisCacheConfig.CACHE_CURRENCIES, key = "#activeOnly ? 'active' : 'all'")
    public List<CurrencyResponse> list(boolean activeOnly) {
        List<Currency> entities = activeOnly
                ? currencyRepository.findByActiveTrueOrderByCodeAsc()
                : currencyRepository.findAllByOrderByCodeAsc();
        return entities.stream().map(currencyMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CurrencyResponse getById(UUID id) {
        return currencyMapper.toResponse(findEntity(id));
    }

    @Transactional
    @CacheEvict(cacheNames = RedisCacheConfig.CACHE_CURRENCIES, allEntries = true)
    public CurrencyResponse update(UUID id, UpdateCurrencyRequest request) {
        Currency entity = findEntity(id);
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (currencyRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new BusinessException(ReferenceDataErrorCode.CURRENCY_CODE_EXISTS,
                    "Currency code already exists: " + code);
        }
        entity.setCode(code);
        entity.setNameEn(request.nameEn().trim());
        entity.setNameKm(request.nameKm().trim());
        entity.setSymbol(request.symbol().trim());
        entity.setDecimals(request.decimals());
        if (request.active() != null) {
            entity.setActive(request.active());
        }
        return currencyMapper.toResponse(currencyRepository.save(entity));
    }

    @Transactional
    @CacheEvict(cacheNames = RedisCacheConfig.CACHE_CURRENCIES, allEntries = true)
    public void delete(UUID id) {
        currencyRepository.delete(findEntity(id));
    }

    private Currency findEntity(UUID id) {
        return currencyRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ReferenceDataErrorCode.CURRENCY_NOT_FOUND));
    }
}
