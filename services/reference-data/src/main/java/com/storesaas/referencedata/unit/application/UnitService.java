package com.storesaas.referencedata.unit.application;

import com.storesaas.platform.exception.BusinessException;
import com.storesaas.referencedata.common.domain.ReferenceDataErrorCode;
import com.storesaas.referencedata.common.infrastructure.RedisCacheConfig;
import com.storesaas.referencedata.unit.api.UnitDtos.CreateUnitRequest;
import com.storesaas.referencedata.unit.api.UnitDtos.UnitResponse;
import com.storesaas.referencedata.unit.api.UnitDtos.UpdateUnitRequest;
import com.storesaas.referencedata.unit.domain.Unit;
import com.storesaas.referencedata.unit.domain.UnitRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class UnitService {

    private final UnitRepository unitRepository;
    private final UnitMapper unitMapper;

    public UnitService(UnitRepository unitRepository, UnitMapper unitMapper) {
        this.unitRepository = unitRepository;
        this.unitMapper = unitMapper;
    }

    @Transactional
    @CacheEvict(cacheNames = RedisCacheConfig.CACHE_UNITS, allEntries = true)
    public UnitResponse create(CreateUnitRequest request) {
        String code = normalizeCode(request.code());
        if (unitRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException(ReferenceDataErrorCode.UNIT_CODE_EXISTS, "Unit code already exists: " + code);
        }
        Unit unit = new Unit();
        unit.setCode(code);
        unit.setNameEn(request.nameEn().trim());
        unit.setNameKm(request.nameKm().trim());
        unit.setBaseUnitCode(normalizeOptionalCode(request.baseUnitCode()));
        unit.setConversionToBase(request.conversionToBase());
        unit.setActive(request.active() == null || request.active());
        return unitMapper.toResponse(unitRepository.save(unit));
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = RedisCacheConfig.CACHE_UNITS, key = "#activeOnly ? 'active' : 'all'")
    public List<UnitResponse> list(boolean activeOnly) {
        List<Unit> entities = activeOnly
                ? unitRepository.findByActiveTrueOrderByCodeAsc()
                : unitRepository.findAllByOrderByCodeAsc();
        return entities.stream().map(unitMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public UnitResponse getById(UUID id) {
        return unitMapper.toResponse(findUnit(id));
    }

    @Transactional(readOnly = true)
    public UnitResponse getByCode(String code) {
        return unitRepository.findByCodeIgnoreCase(normalizeCode(code))
                .map(unitMapper::toResponse)
                .orElseThrow(() -> new BusinessException(ReferenceDataErrorCode.UNIT_NOT_FOUND));
    }

    @Transactional
    @CacheEvict(cacheNames = RedisCacheConfig.CACHE_UNITS, allEntries = true)
    public UnitResponse update(UUID id, UpdateUnitRequest request) {
        Unit unit = findUnit(id);
        String code = normalizeCode(request.code());
        if (unitRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new BusinessException(ReferenceDataErrorCode.UNIT_CODE_EXISTS, "Unit code already exists: " + code);
        }
        unit.setCode(code);
        unit.setNameEn(request.nameEn().trim());
        unit.setNameKm(request.nameKm().trim());
        unit.setBaseUnitCode(normalizeOptionalCode(request.baseUnitCode()));
        unit.setConversionToBase(request.conversionToBase());
        if (request.active() != null) {
            unit.setActive(request.active());
        }
        return unitMapper.toResponse(unitRepository.save(unit));
    }

    @Transactional
    @CacheEvict(cacheNames = RedisCacheConfig.CACHE_UNITS, allEntries = true)
    public void delete(UUID id) {
        unitRepository.delete(findUnit(id));
    }

    private Unit findUnit(UUID id) {
        return unitRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ReferenceDataErrorCode.UNIT_NOT_FOUND));
    }

    private static String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private static String normalizeOptionalCode(String code) {
        return (code == null || code.isBlank()) ? null : normalizeCode(code);
    }
}
