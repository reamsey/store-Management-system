package com.storesaas.business.branch.application;

import com.storesaas.business.branch.api.BranchDtos.BranchResponse;
import com.storesaas.business.branch.api.BranchDtos.CreateBranchRequest;
import com.storesaas.business.branch.api.BranchDtos.UpdateBranchRequest;
import com.storesaas.business.branch.domain.Branch;
import com.storesaas.business.branch.domain.BranchRepository;
import com.storesaas.business.branch.domain.BranchStatus;
import com.storesaas.business.business.infrastructure.BusinessEventPublisher;
import com.storesaas.business.common.application.PaginationSupport;
import com.storesaas.business.common.domain.BusinessErrorCode;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
public class BranchService {

    private final BranchRepository branchRepository;
    private final BranchMapper branchMapper;
    private final BusinessEventPublisher eventPublisher;

    public BranchService(
            BranchRepository branchRepository,
            BranchMapper branchMapper,
            BusinessEventPublisher eventPublisher) {
        this.branchRepository = branchRepository;
        this.branchMapper = branchMapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public BranchResponse create(CreateBranchRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (branchRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException(BusinessErrorCode.BRANCH_CODE_EXISTS,
                    "Branch code already exists: " + code);
        }

        Branch branch = new Branch();
        branch.setCode(code);
        branch.setName(request.name().trim());
        branch.setAddress(trimToNull(request.address()));
        branch.setPhone(trimToNull(request.phone()));
        branch.setHeadquarters(false);
        branch.setStatus(BranchStatus.ACTIVE);

        Branch saved = branchRepository.save(branch);
        eventPublisher.publishBranchCreated(saved);
        return branchMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public BranchResponse getById(UUID id) {
        return branchMapper.toResponse(findBranch(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<BranchResponse> list(PageRequestParams params) {
        Page<Branch> page = branchRepository.findAll(PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, branchMapper::toResponse);
    }

    @Transactional
    public BranchResponse update(UUID id, UpdateBranchRequest request) {
        Branch branch = findBranch(id);
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (branchRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new BusinessException(BusinessErrorCode.BRANCH_CODE_EXISTS,
                    "Branch code already exists: " + code);
        }

        branch.setCode(code);
        branch.setName(request.name().trim());
        branch.setAddress(trimToNull(request.address()));
        branch.setPhone(trimToNull(request.phone()));
        if (request.status() != null) {
            branch.setStatus(request.status());
        }
        return branchMapper.toResponse(branchRepository.save(branch));
    }

    @Transactional
    public void delete(UUID id) {
        Branch branch = findBranch(id);
        if (branch.isHeadquarters()) {
            throw new BusinessException(BusinessErrorCode.BRANCH_HQ_DELETE_FORBIDDEN);
        }
        branchRepository.delete(branch);
    }

    private Branch findBranch(UUID id) {
        return branchRepository.findById(id)
                .orElseThrow(() -> new BusinessException(BusinessErrorCode.BRANCH_NOT_FOUND));
    }

    private static String trimToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
