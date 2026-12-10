package com.storesaas.user.user.application;

import com.storesaas.user.user.api.UserDtos.BranchAssignmentResponse;
import com.storesaas.user.user.api.UserDtos.UserResponse;
import com.storesaas.user.user.domain.BranchAssignment;
import com.storesaas.user.user.domain.UserProfile;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper
public interface UserMapper {

    BranchAssignmentResponse toBranchResponse(BranchAssignment assignment);

    @Mapping(target = "branches", source = "branches")
    UserResponse toResponse(UserProfile user, List<BranchAssignmentResponse> branches);
}
