package com.storesaas.accesscontrol.role.application;

import com.storesaas.accesscontrol.assignment.domain.StaffRoleAssignment;
import com.storesaas.accesscontrol.assignment.domain.StaffRoleAssignmentRepository;
import com.storesaas.accesscontrol.common.application.PaginationSupport;
import com.storesaas.accesscontrol.common.domain.AccessControlErrorCode;
import com.storesaas.accesscontrol.events.infrastructure.AccessControlEventPublisher;
import com.storesaas.accesscontrol.permission.application.PermissionCatalog;
import com.storesaas.accesscontrol.permission.domain.Permission;
import com.storesaas.accesscontrol.role.api.RoleDtos.CreateRoleRequest;
import com.storesaas.accesscontrol.role.api.RoleDtos.RoleDto;
import com.storesaas.accesscontrol.role.api.RoleDtos.UpdateRoleRequest;
import com.storesaas.accesscontrol.role.domain.Role;
import com.storesaas.accesscontrol.role.domain.RoleRepository;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class RoleService {

    private final RoleRepository roleRepository;
    private final PermissionCatalog permissionCatalog;
    private final StaffRoleAssignmentRepository assignmentRepository;
    private final RoleMapper roleMapper;
    private final AccessControlEventPublisher eventPublisher;

    public RoleService(
            RoleRepository roleRepository,
            PermissionCatalog permissionCatalog,
            StaffRoleAssignmentRepository assignmentRepository,
            RoleMapper roleMapper,
            AccessControlEventPublisher eventPublisher) {
        this.roleRepository = roleRepository;
        this.permissionCatalog = permissionCatalog;
        this.assignmentRepository = assignmentRepository;
        this.roleMapper = roleMapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public List<RoleDto> seedDefaultRolesForCurrentTenant() {
        permissionCatalog.ensureAllSeeded();
        List<Role> seeded = new ArrayList<>();
        for (DefaultRoleCatalog.RoleTemplate template : DefaultRoleCatalog.DEFAULT_ROLES) {
            Role role = roleRepository.findByCodeIgnoreCase(template.code())
                    .orElseGet(() -> createSystemRole(template));
            seeded.add(role);
        }
        return seeded.stream().map(roleMapper::toDto).toList();
    }

    @Transactional
    public void bootstrapNewBusiness(String ownerUserId, UUID defaultBranchId) {
        seedDefaultRolesForCurrentTenant();
        if (ownerUserId == null || ownerUserId.isBlank()) {
            return;
        }
        Role ownerRole = roleRepository.findByCodeIgnoreCase(DefaultRoleCatalog.ROLE_OWNER)
                .orElseThrow(() -> new BusinessException(AccessControlErrorCode.ROLE_NOT_FOUND, "OWNER role missing"));
        if (!assignmentRepository.existsActiveAssignment(ownerUserId, ownerRole.getId(), null)) {
            StaffRoleAssignment assignment = new StaffRoleAssignment();
            assignment.setBusinessId(TenantContext.requireBusinessId());
            assignment.setUserId(ownerUserId);
            assignment.setRole(ownerRole);
            assignment.setBranchId(null);
            assignment.setActive(true);
            assignmentRepository.save(assignment);
            eventPublisher.publishRoleChanged(ownerRole, "ASSIGNED", ownerUserId, defaultBranchId);
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<RoleDto> listRoles(Boolean active, String query, PageRequestParams params) {
        boolean hasQuery = query != null && !query.isBlank();
        String pattern = hasQuery ? "%" + query.trim().toLowerCase(Locale.ROOT) + "%" : "";
        Page<Role> page = roleRepository.search(active, hasQuery, pattern, PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, roleMapper::toDto);
    }

    @Transactional(readOnly = true)
    public RoleDto getRole(UUID id) {
        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new BusinessException(AccessControlErrorCode.ROLE_NOT_FOUND));
        return roleMapper.toDto(role);
    }

    @Transactional
    public RoleDto createCustomRole(CreateRoleRequest request) {
        String normalizedCode = request.code().trim().toUpperCase(Locale.ROOT);
        if (roleRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new BusinessException(
                    AccessControlErrorCode.ROLE_CODE_EXISTS,
                    "Role code already exists: " + normalizedCode);
        }
        Set<Permission> permissions = permissionCatalog.resolvePermissions(request.permissionCodes());
        Role role = new Role();
        role.setBusinessId(TenantContext.requireBusinessId());
        role.setCode(normalizedCode);
        role.setName(request.name().trim());
        role.setDescription(trimToNull(request.description()));
        role.setSystemRole(false);
        role.setActive(true);
        role.setPermissions(permissions);

        Role saved = roleRepository.save(role);
        eventPublisher.publishRoleChanged(saved, "CREATED", null, null);
        return roleMapper.toDto(saved);
    }

    @Transactional
    public RoleDto updateRole(UUID id, UpdateRoleRequest request) {
        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new BusinessException(AccessControlErrorCode.ROLE_NOT_FOUND));
        boolean desiredActive = request.active() == null ? role.isActive() : request.active();
        if (role.isSystemRole() && !desiredActive) {
            throw new BusinessException(AccessControlErrorCode.SYSTEM_ROLE_LOCKED);
        }
        boolean wasActive = role.isActive();
        role.setName(request.name().trim());
        role.setDescription(trimToNull(request.description()));
        role.setActive(desiredActive);
        if (request.permissionCodes() != null) {
            role.setPermissions(permissionCatalog.resolvePermissions(request.permissionCodes()));
        }

        Role saved = roleRepository.save(role);
        String changeType = (wasActive && !desiredActive) ? "DEACTIVATED" : "UPDATED";
        eventPublisher.publishRoleChanged(saved, changeType, null, null);
        return roleMapper.toDto(saved);
    }

    private Role createSystemRole(DefaultRoleCatalog.RoleTemplate template) {
        Role role = new Role();
        role.setBusinessId(TenantContext.requireBusinessId());
        role.setCode(template.code());
        role.setName(template.name());
        role.setDescription(template.description());
        role.setSystemRole(true);
        role.setActive(true);
        role.setPermissions(permissionCatalog.resolvePermissions(template.permissionCodes()));
        return roleRepository.save(role);
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
