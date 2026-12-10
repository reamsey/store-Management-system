package com.storesaas.accesscontrol.assignment.application;

import com.storesaas.accesscontrol.assignment.api.AssignmentDtos.AssignRoleRequest;
import com.storesaas.accesscontrol.assignment.api.AssignmentDtos.AssignmentDto;
import com.storesaas.accesscontrol.assignment.api.AssignmentDtos.EffectivePermissionsDto;
import com.storesaas.accesscontrol.assignment.domain.StaffRoleAssignment;
import com.storesaas.accesscontrol.assignment.domain.StaffRoleAssignmentRepository;
import com.storesaas.accesscontrol.common.application.PaginationSupport;
import com.storesaas.accesscontrol.common.domain.AccessControlErrorCode;
import com.storesaas.accesscontrol.events.infrastructure.AccessControlEventPublisher;
import com.storesaas.accesscontrol.permission.application.PermissionCatalog;
import com.storesaas.accesscontrol.permission.domain.Permission;
import com.storesaas.accesscontrol.role.application.DefaultRoleCatalog;
import com.storesaas.accesscontrol.role.domain.Role;
import com.storesaas.accesscontrol.role.domain.RoleRepository;
import com.storesaas.accesscontrol.staff.domain.StaffMember;
import com.storesaas.accesscontrol.staff.domain.StaffMemberRepository;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.security.CurrentUser;
import com.storesaas.platform.security.CurrentUserProvider;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AssignmentService {

    private final StaffRoleAssignmentRepository assignmentRepository;
    private final RoleRepository roleRepository;
    private final StaffMemberRepository staffMemberRepository;
    private final AssignmentMapper assignmentMapper;
    private final AccessControlEventPublisher eventPublisher;

    public AssignmentService(
            StaffRoleAssignmentRepository assignmentRepository,
            RoleRepository roleRepository,
            StaffMemberRepository staffMemberRepository,
            AssignmentMapper assignmentMapper,
            AccessControlEventPublisher eventPublisher) {
        this.assignmentRepository = assignmentRepository;
        this.roleRepository = roleRepository;
        this.staffMemberRepository = staffMemberRepository;
        this.assignmentMapper = assignmentMapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public PageResponse<AssignmentDto> listAssignments(String userId, Boolean active, PageRequestParams params) {
        String normalizedUserId = (userId == null || userId.isBlank()) ? null : userId.trim();
        Page<StaffRoleAssignment> page = assignmentRepository.search(
                normalizedUserId,
                active,
                PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, assignmentMapper::toDto);
    }

    @Transactional
    public AssignmentDto assignRole(AssignRoleRequest request) {
        String targetUserId = request.userId().trim();
        Role role = roleRepository.findById(request.roleId())
                .orElseThrow(() -> new BusinessException(AccessControlErrorCode.ROLE_NOT_FOUND));
        if (!role.isActive()) {
            throw new BusinessException(AccessControlErrorCode.ROLE_INACTIVE);
        }
        if (DefaultRoleCatalog.ROLE_OWNER.equalsIgnoreCase(role.getCode()) && !canManageOwnerRole()) {
            throw new BusinessException(AccessControlErrorCode.FORBIDDEN_ROLE_ASSIGNMENT);
        }
        if (assignmentRepository.existsActiveAssignment(targetUserId, role.getId(), request.branchId())) {
            throw new BusinessException(AccessControlErrorCode.ASSIGNMENT_EXISTS);
        }

        StaffRoleAssignment assignment = new StaffRoleAssignment();
        assignment.setBusinessId(TenantContext.requireBusinessId());
        assignment.setUserId(targetUserId);
        assignment.setRole(role);
        assignment.setBranchId(request.branchId());
        assignment.setActive(true);
        staffMemberRepository.findByKeycloakUserId(targetUserId)
                .ifPresent(staff -> assignment.setUserProfileId(staff.getUserProfileId()));

        StaffRoleAssignment saved = assignmentRepository.save(assignment);
        eventPublisher.publishRoleChanged(role, "ASSIGNED", targetUserId, request.branchId());
        return assignmentMapper.toDto(saved);
    }

    @Transactional
    public void revokeAssignment(UUID id) {
        StaffRoleAssignment assignment = assignmentRepository.findById(id)
                .orElseThrow(() -> new BusinessException(AccessControlErrorCode.ASSIGNMENT_NOT_FOUND));
        if (DefaultRoleCatalog.ROLE_OWNER.equalsIgnoreCase(assignment.getRole().getCode()) && !canManageOwnerRole()) {
            throw new BusinessException(AccessControlErrorCode.FORBIDDEN_ROLE_ASSIGNMENT);
        }
        if (!assignment.isActive()) {
            return;
        }
        assignment.setActive(false);
        assignmentRepository.save(assignment);
        eventPublisher.publishRoleChanged(
                assignment.getRole(),
                "REVOKED",
                assignment.getUserId(),
                assignment.getBranchId());
    }

    @Transactional(readOnly = true)
    public EffectivePermissionsDto getEffectivePermissionsForCurrentUser(UUID branchId) {
        CurrentUser currentUser = CurrentUserProvider.requireCurrentUser();
        String businessId = TenantContext.getBusinessId().orElse(currentUser.businessId());

        if (hasCurrentUserRole("PLATFORM_ADMIN")) {
            return new EffectivePermissionsDto(
                    currentUser.userId(),
                    businessId,
                    branchId,
                    List.of("PLATFORM_ADMIN"),
                    PermissionCatalog.ALL_CODES);
        }

        List<StaffRoleAssignment> assignments = assignmentRepository.findEffectiveAssignments(
                currentUser.userId(),
                branchId);

        Set<String> roleCodes = new LinkedHashSet<>();
        Set<String> permissions = new LinkedHashSet<>();
        for (StaffRoleAssignment assignment : assignments) {
            Role role = assignment.getRole();
            roleCodes.add(role.getCode());
            for (Permission permission : role.getPermissions()) {
                permissions.add(permission.getCode());
            }
        }

        return new EffectivePermissionsDto(
                currentUser.userId(),
                businessId,
                branchId,
                roleCodes.stream().sorted().toList(),
                permissions.stream().sorted().toList());
    }

    @Transactional
    public void syncStaffMember(
            UUID userProfileId,
            String keycloakUserId,
            String username,
            String name,
            String email,
            String status) {
        if (keycloakUserId == null || keycloakUserId.isBlank()) {
            return;
        }
        String businessId = TenantContext.requireBusinessId();
        StaffMember staff = staffMemberRepository.findByKeycloakUserId(keycloakUserId)
                .orElseGet(StaffMember::new);
        staff.setBusinessId(businessId);
        staff.setUserProfileId(userProfileId);
        staff.setKeycloakUserId(keycloakUserId);
        staff.setUsername(username != null && !username.isBlank() ? username : keycloakUserId);
        staff.setName(name != null && !name.isBlank() ? name : staff.getUsername());
        staff.setEmail(email != null && !email.isBlank() ? email : staff.getUsername() + "@local");
        staff.setStatus(status != null && !status.isBlank() ? status : "ACTIVE");
        staffMemberRepository.save(staff);

        if (userProfileId != null) {
            List<StaffRoleAssignment> existingAssignments = assignmentRepository.findByUserId(keycloakUserId);
            for (StaffRoleAssignment assignment : existingAssignments) {
                if (assignment.getUserProfileId() == null) {
                    assignment.setUserProfileId(userProfileId);
                    assignmentRepository.save(assignment);
                }
            }
        }
    }

    private boolean canManageOwnerRole() {
        return hasCurrentUserRole("OWNER") || hasCurrentUserRole("PLATFORM_ADMIN");
    }

    private boolean hasCurrentUserRole(String roleName) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> ("ROLE_" + roleName).equals(a.getAuthority()))) {
            return true;
        }
        return CurrentUserProvider.getCurrentUser()
                .map(user -> user.hasRole(roleName))
                .orElse(false);
    }
}
