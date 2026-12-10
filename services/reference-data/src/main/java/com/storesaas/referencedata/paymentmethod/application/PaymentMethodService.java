package com.storesaas.referencedata.paymentmethod.application;

import com.storesaas.platform.exception.BusinessException;
import com.storesaas.referencedata.common.domain.ReferenceDataErrorCode;
import com.storesaas.referencedata.common.infrastructure.RedisCacheConfig;
import com.storesaas.referencedata.paymentmethod.api.PaymentMethodDtos.CreatePaymentMethodRequest;
import com.storesaas.referencedata.paymentmethod.api.PaymentMethodDtos.PaymentMethodResponse;
import com.storesaas.referencedata.paymentmethod.api.PaymentMethodDtos.UpdatePaymentMethodRequest;
import com.storesaas.referencedata.paymentmethod.domain.PaymentMethod;
import com.storesaas.referencedata.paymentmethod.domain.PaymentMethodRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class PaymentMethodService {

    private final PaymentMethodRepository paymentMethodRepository;
    private final PaymentMethodMapper paymentMethodMapper;

    public PaymentMethodService(
            PaymentMethodRepository paymentMethodRepository,
            PaymentMethodMapper paymentMethodMapper) {
        this.paymentMethodRepository = paymentMethodRepository;
        this.paymentMethodMapper = paymentMethodMapper;
    }

    @Transactional
    @CacheEvict(cacheNames = RedisCacheConfig.CACHE_PAYMENT_METHODS, allEntries = true)
    public PaymentMethodResponse create(CreatePaymentMethodRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (paymentMethodRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException(ReferenceDataErrorCode.PAYMENT_METHOD_CODE_EXISTS,
                    "Payment method code already exists: " + code);
        }
        PaymentMethod entity = new PaymentMethod();
        entity.setCode(code);
        entity.setNameEn(request.nameEn().trim());
        entity.setNameKm(request.nameKm().trim());
        entity.setRequiresReference(Boolean.TRUE.equals(request.requiresReference()));
        entity.setActive(request.active() == null || request.active());
        return paymentMethodMapper.toResponse(paymentMethodRepository.save(entity));
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = RedisCacheConfig.CACHE_PAYMENT_METHODS, key = "#activeOnly ? 'active' : 'all'")
    public List<PaymentMethodResponse> list(boolean activeOnly) {
        List<PaymentMethod> entities = activeOnly
                ? paymentMethodRepository.findByActiveTrueOrderByCodeAsc()
                : paymentMethodRepository.findAllByOrderByCodeAsc();
        return entities.stream().map(paymentMethodMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PaymentMethodResponse getById(UUID id) {
        return paymentMethodMapper.toResponse(findEntity(id));
    }

    @Transactional
    @CacheEvict(cacheNames = RedisCacheConfig.CACHE_PAYMENT_METHODS, allEntries = true)
    public PaymentMethodResponse update(UUID id, UpdatePaymentMethodRequest request) {
        PaymentMethod entity = findEntity(id);
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (paymentMethodRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new BusinessException(ReferenceDataErrorCode.PAYMENT_METHOD_CODE_EXISTS,
                    "Payment method code already exists: " + code);
        }
        entity.setCode(code);
        entity.setNameEn(request.nameEn().trim());
        entity.setNameKm(request.nameKm().trim());
        if (request.requiresReference() != null) {
            entity.setRequiresReference(request.requiresReference());
        }
        if (request.active() != null) {
            entity.setActive(request.active());
        }
        return paymentMethodMapper.toResponse(paymentMethodRepository.save(entity));
    }

    @Transactional
    @CacheEvict(cacheNames = RedisCacheConfig.CACHE_PAYMENT_METHODS, allEntries = true)
    public void delete(UUID id) {
        paymentMethodRepository.delete(findEntity(id));
    }

    private PaymentMethod findEntity(UUID id) {
        return paymentMethodRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ReferenceDataErrorCode.PAYMENT_METHOD_NOT_FOUND));
    }
}
