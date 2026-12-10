package com.storesaas.accesscontrol.role.application;

import com.storesaas.accesscontrol.permission.domain.Permission;
import com.storesaas.accesscontrol.role.api.RoleDtos.RoleDto;
import com.storesaas.accesscontrol.role.domain.Role;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;
import java.util.Set;

@Mapper
public interface RoleMapper {

    @Mapping(target = "permissionCodes", expression = "java(mapPermissionCodes(entity.getPermissions()))")
    RoleDto toDto(Role entity);

    default List<String> mapPermissionCodes(Set<Permission> permissions) {
        if (permissions == null || permissions.isEmpty()) {
            return List.of();
        }
        return permissions.stream()
                .map(Permission::getCode)
                .sorted()
                .toList();
    }
}
