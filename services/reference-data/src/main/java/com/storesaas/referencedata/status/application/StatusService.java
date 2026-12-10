package com.storesaas.referencedata.status.application;

import com.storesaas.platform.exception.BusinessException;
import com.storesaas.referencedata.common.domain.ReferenceDataErrorCode;
import com.storesaas.referencedata.common.infrastructure.RedisCacheConfig;
import com.storesaas.referencedata.status.api.StatusDtos.CreateStatusRequest;
import com.storesaas.referencedata.status.api.StatusDtos.StatusResponse;
import com.storesaas.referencedata.status.api.StatusDtos.UpdateStatusRequest;
import com.storesaas.referencedata.status.domain.Status;
import com.storesaas.referencedata.status.domain.StatusRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class StatusService {

    private final StatusRepository statusRepository;
    private final StatusMapper statusMapper;

    public StatusService(StatusRepository statusRepository, StatusMapper statusMapper) {
        this.statusRepository = statusRepository;
        this.statusMapper = statusMapper;
    }

    @Transactional
    @CacheEvict(cacheNames = RedisCacheConfig.CACHE_STATUSES, allEntries = true)
    public StatusResponse create(CreateStatusRequest request) {
        String domain = normalize(request.domain());
        String code = normalize(request.code());
        if (statusRepository.existsByDomainIgnoreCaseAndCodeIgnoreCase(domain, code)) {
            throw new BusinessException(ReferenceDataErrorCode.STATUS_EXISTS,
                    "Status already exists for " + domain + ":" + code);
        }
        Status entity = new Status();
        entity.setDomain(domain);
        entity.setCode(code);
        entity.setNameEn(request.nameEn().trim());
        entity.setNameKm(request.nameKm().trim());
        entity.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        entity.setActive(request.active() == null || request.active());
        return statusMapper.toResponse(statusRepository.save(entity));
    }

    @Transactional(readOnly = true)
    @Cacheable(
            cacheNames = RedisCacheConfig.CACHE_STATUSES,
            key = "(#domain == null || #domain.isBlank()) ? 'all' : #domain.trim().toUpperCase()")
    public List<StatusResponse> list(String domain) {
        List<Status> entities = (domain == null || domain.isBlank())
                ? statusRepository.findAllByOrderByDomainAscSortOrderAscCodeAsc()
                : statusRepository.findByDomainIgnoreCaseOrderBySortOrderAscCodeAsc(normalize(domain));
        return entities.stream().map(statusMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public StatusResponse getById(UUID id) {
        return statusMapper.toResponse(findEntity(id));
    }

    @Transactional
    @CacheEvict(cacheNames = RedisCacheConfig.CACHE_STATUSES, allEntries = true)
    public StatusResponse update(UUID id, UpdateStatusRequest request) {
        Status entity = findEntity(id);
        String domain = normalize(request.domain());
        String code = normalize(request.code());
        if (statusRepository.existsByDomainIgnoreCaseAndCodeIgnoreCaseAndIdNot(domain, code, id)) {
            throw new BusinessException(ReferenceDataErrorCode.STATUS_EXISTS,
                    "Status already exists for " + domain + ":" + code);
        }
        entity.setDomain(domain);
        entity.setCode(code);
        entity.setNameEn(request.nameEn().trim());
        entity.setNameKm(request.nameKm().trim());
        if (request.sortOrder() != null) {
            entity.setSortOrder(request.sortOrder());
        }
        if (request.active() != null) {
            entity.setActive(request.active());
        }
        return statusMapper.toResponse(statusRepository.save(entity));
    }

    @Transactional
    @CacheEvict(cacheNames = RedisCacheConfig.CACHE_STATUSES, allEntries = true)
    public void delete(UUID id) {
        statusRepository.delete(findEntity(id));
    }

    private Status findEntity(UUID id) {
        return statusRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ReferenceDataErrorCode.STATUS_NOT_FOUND));
    }

    private static String normalize(String value) {
        return value.trim().toUpperCase(Locale.ROOT);
    }
}
