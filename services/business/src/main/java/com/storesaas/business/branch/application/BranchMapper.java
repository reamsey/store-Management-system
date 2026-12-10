package com.storesaas.business.branch.application;

import com.storesaas.business.branch.api.BranchDtos.BranchResponse;
import com.storesaas.business.branch.domain.Branch;
import org.mapstruct.Mapper;

@Mapper
public interface BranchMapper {

    BranchResponse toResponse(Branch entity);
}
