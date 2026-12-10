package com.storesaas.accesscontrol.assignment.application;

import com.storesaas.accesscontrol.assignment.api.AssignmentDtos.AssignmentDto;
import com.storesaas.accesscontrol.assignment.domain.StaffRoleAssignment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface AssignmentMapper {

    @Mapping(target = "roleId", source = "role.id")
    @Mapping(target = "roleCode", source = "role.code")
    @Mapping(target = "roleName", source = "role.name")
    AssignmentDto toDto(StaffRoleAssignment entity);
}
