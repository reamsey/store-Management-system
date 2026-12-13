package com.storesaas.user.user.application;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.security.CurrentUserProvider;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import com.storesaas.user.common.application.PaginationSupport;
import com.storesaas.user.common.domain.UserErrorCode;
import com.storesaas.user.user.api.UserDtos.BranchAssignmentResponse;
import com.storesaas.user.user.api.UserDtos.CreateUserRequest;
import com.storesaas.user.user.api.UserDtos.UpdateUserRequest;
import com.storesaas.user.user.api.UserDtos.UserResponse;
import com.storesaas.user.user.domain.BranchAssignment;
import com.storesaas.user.user.domain.BranchAssignmentRepository;
import com.storesaas.user.user.domain.UserProfile;
import com.storesaas.user.user.domain.UserProfileRepository;
import com.storesaas.user.user.domain.UserStatus;
import com.storesaas.user.user.infrastructure.KeycloakUserProvisioner;
import com.storesaas.user.user.infrastructure.KeycloakUserProvisioner.CreateKeycloakUserCommand;
import com.storesaas.user.user.infrastructure.KeycloakUserProvisioner.KeycloakUserSnapshot;
import com.storesaas.user.user.infrastructure.UserEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserProfileRepository userRepository;
    private final BranchAssignmentRepository branchAssignmentRepository;
    private final UserMapper userMapper;
    private final KeycloakUserProvisioner keycloakProvisioner;
    private final UserEventPublisher eventPublisher;

    public UserService(
            UserProfileRepository userRepository,
            BranchAssignmentRepository branchAssignmentRepository,
            UserMapper userMapper,
            KeycloakUserProvisioner keycloakProvisioner,
            UserEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.branchAssignmentRepository = branchAssignmentRepository;
        this.userMapper = userMapper;
        this.keycloakProvisioner = keycloakProvisioner;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        String username = request.username().trim().toLowerCase(Locale.ROOT);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsGloballyByUsername(username)) {
            throw new BusinessException(UserErrorCode.USER_USERNAME_EXISTS,
                    "Username is already registered: " + username);
        }
        if (userRepository.existsGloballyByEmail(email)) {
            throw new BusinessException(UserErrorCode.USER_EMAIL_EXISTS,
                    "Email is already registered: " + email);
        }

        String businessId = TenantContext.requireBusinessId();
        List<UUID> distinctBranchIds = normalizeBranchIds(request.branchIds(), request.primaryBranchId());

        String roleCode = normalizeRoleCode(request.roleCode());
        String keycloakUserId = keycloakProvisioner.createUser(new CreateKeycloakUserCommand(
                businessId,
                username,
                request.name().trim(),
                email,
                request.temporaryPassword(),
                distinctBranchIds,
                roleCode));

        UserProfile user = new UserProfile();
        user.setKeycloakUserId(keycloakUserId);
        user.setUsername(username);
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPhone(trimToNull(request.phone()));
        user.setAvatarMediaId(request.avatarMediaId());
        user.setPlatformAdmin(false);
        user.setStatus(UserStatus.ACTIVE);
        user.setRoleCode(roleCode);
        UserProfile savedUser = userRepository.save(user);

        List<BranchAssignmentResponse> assignments = saveBranchAssignments(
                savedUser.getId(), distinctBranchIds, request.primaryBranchId());

        eventPublisher.publishCreated(savedUser, distinctBranchIds);
        return userMapper.toResponse(savedUser, assignments);
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUserProfile() {
        String subject = CurrentUserProvider.requireCurrentUser().userId();
        UserProfile user = userRepository.findByKeycloakUserId(subject)
                .orElseThrow(() -> new BusinessException(UserErrorCode.USER_NOT_FOUND));
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getById(UUID id) {
        return toResponse(findUser(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> search(UserStatus status, String query, PageRequestParams params) {
        String pattern = toLikePattern(query);
        Page<UserProfile> page = userRepository.search(
                status,
                pattern != null,
                pattern != null ? pattern : "",
                PaginationSupport.toPageable(params));

        List<UserProfile> users = page.getContent();
        if (users.isEmpty()) {
            return PageResponse.of(List.of(), page.getNumber(), page.getSize(), page.getTotalElements());
        }

        List<UUID> userIds = users.stream().map(UserProfile::getId).toList();
        Map<UUID, List<BranchAssignmentResponse>> branchesByUser = branchAssignmentRepository
                .findByUserProfileIdIn(userIds).stream()
                .collect(Collectors.groupingBy(
                        BranchAssignment::getUserProfileId,
                        Collectors.mapping(userMapper::toBranchResponse, Collectors.toList())));

        List<UserResponse> responses = users.stream()
                .map(u -> userMapper.toResponse(u, branchesByUser.getOrDefault(u.getId(), List.of())))
                .toList();
        return PageResponse.of(responses, page.getNumber(), page.getSize(), page.getTotalElements());
    }

    @Transactional
    public UserResponse update(UUID id, UpdateUserRequest request) {
        UserProfile user = findUser(id);
        String trimmedName = request.name().trim();
        String roleCode = normalizeRoleCode(request.roleCode());
        user.setName(trimmedName);
        user.setPhone(trimToNull(request.phone()));
        user.setAvatarMediaId(request.avatarMediaId());
        if (roleCode != null) {
            user.setRoleCode(roleCode);
        }
        UserProfile saved = userRepository.save(user);
        keycloakProvisioner.updateUser(saved.getKeycloakUserId(), trimmedName, roleCode);

        branchAssignmentRepository.deleteByUserProfileId(saved.getId());
        branchAssignmentRepository.flush();
        List<UUID> distinctBranchIds = normalizeBranchIds(request.branchIds(), request.primaryBranchId());
        List<BranchAssignmentResponse> assignments = saveBranchAssignments(
                saved.getId(), distinctBranchIds, request.primaryBranchId());

        return userMapper.toResponse(saved, assignments);
    }

    @Transactional
    public void delete(UUID id) {
        UserProfile user = findUser(id);
        CurrentUserProvider.getCurrentUser().ifPresent(current -> {
            if (user.getKeycloakUserId().equals(current.userId())) {
                throw new BusinessException(UserErrorCode.USER_SELF_DISABLE_FORBIDDEN);
            }
        });
        keycloakProvisioner.deleteUser(user.getKeycloakUserId());
        branchAssignmentRepository.deleteByUserProfileId(id);
        branchAssignmentRepository.flush();
        userRepository.delete(user);
    }

    @Transactional
    public UserResponse disable(UUID id) {
        UserProfile user = findUser(id);
        CurrentUserProvider.getCurrentUser().ifPresent(current -> {
            if (user.getKeycloakUserId().equals(current.userId())) {
                throw new BusinessException(UserErrorCode.USER_SELF_DISABLE_FORBIDDEN);
            }
        });
        if (user.getStatus() == UserStatus.DISABLED) {
            throw new BusinessException(UserErrorCode.USER_ALREADY_DISABLED);
        }

        keycloakProvisioner.setUserEnabled(user.getKeycloakUserId(), false);
        user.setStatus(UserStatus.DISABLED);
        UserProfile saved = userRepository.save(user);

        List<BranchAssignmentResponse> assignments = branchAssignmentRepository.findByUserProfileId(saved.getId())
                .stream()
                .map(userMapper::toBranchResponse)
                .toList();
        List<UUID> branchIds = assignments.stream().map(BranchAssignmentResponse::branchId).toList();
        eventPublisher.publishDisabled(saved, branchIds);
        return userMapper.toResponse(saved, assignments);
    }

    @Transactional
    public UserResponse enable(UUID id) {
        UserProfile user = findUser(id);
        if (user.getStatus() == UserStatus.ACTIVE) {
            throw new BusinessException(UserErrorCode.USER_ALREADY_ACTIVE);
        }

        keycloakProvisioner.setUserEnabled(user.getKeycloakUserId(), true);
        user.setStatus(UserStatus.ACTIVE);
        return toResponse(userRepository.save(user));
    }

    @Transactional
    public List<UserResponse> syncFromKeycloak() {
        String businessId = TenantContext.requireBusinessId();
        List<KeycloakUserSnapshot> kcUsers = keycloakProvisioner.listUsersByBusinessId(businessId);
        List<UserResponse> synced = new ArrayList<>();
        for (KeycloakUserSnapshot kcUser : kcUsers) {
            String username = kcUser.username().trim().toLowerCase(Locale.ROOT);
            String email = kcUser.email().trim().toLowerCase(Locale.ROOT);
            String roleCode = normalizeRoleCode(kcUser.roleCode());
            var existingOpt = userRepository.findByKeycloakUserId(kcUser.keycloakUserId());
            if (existingOpt.isPresent()) {
                UserProfile existing = existingOpt.get();
                if (existing.getRoleCode() == null && roleCode != null) {
                    existing.setRoleCode(roleCode);
                    existing = userRepository.save(existing);
                }
                synced.add(toResponse(existing));
                continue;
            }
            if (userRepository.existsGloballyByUsername(username) || userRepository.existsGloballyByEmail(email)) {
                continue;
            }
            UserProfile created = new UserProfile();
            created.setKeycloakUserId(kcUser.keycloakUserId());
            created.setUsername(username);
            created.setName(kcUser.name().trim());
            created.setEmail(email);
            created.setPlatformAdmin("PLATFORM_ADMIN".equalsIgnoreCase(roleCode));
            created.setStatus(kcUser.enabled() ? UserStatus.ACTIVE : UserStatus.DISABLED);
            created.setRoleCode(roleCode);
            UserProfile saved = userRepository.save(created);
            List<UUID> distinctBranchIds = normalizeBranchIds(kcUser.branchIds(), null);
            List<BranchAssignmentResponse> assignments = saveBranchAssignments(saved.getId(), distinctBranchIds, null);
            synced.add(userMapper.toResponse(saved, assignments));
        }
        return synced;
    }

    private UserResponse toResponse(UserProfile user) {
        List<BranchAssignmentResponse> assignments = branchAssignmentRepository.findByUserProfileId(user.getId())
                .stream()
                .map(userMapper::toBranchResponse)
                .toList();
        return userMapper.toResponse(user, assignments);
    }

    private List<BranchAssignmentResponse> saveBranchAssignments(
            UUID userProfileId,
            List<UUID> branchIds,
            UUID primaryBranchId) {
        if (branchIds.isEmpty()) {
            return List.of();
        }
        UUID resolvedPrimary = primaryBranchId != null ? primaryBranchId : branchIds.getFirst();
        List<BranchAssignment> entities = branchIds.stream().map(branchId -> {
            BranchAssignment ba = new BranchAssignment();
            ba.setUserProfileId(userProfileId);
            ba.setBranchId(branchId);
            ba.setPrimaryBranch(branchId.equals(resolvedPrimary));
            return ba;
        }).toList();
        return branchAssignmentRepository.saveAll(entities).stream()
                .map(userMapper::toBranchResponse)
                .toList();
    }

    private static List<UUID> normalizeBranchIds(List<UUID> branchIds, UUID primaryBranchId) {
        Set<UUID> set = new LinkedHashSet<>();
        if (branchIds != null) {
            for (UUID id : branchIds) {
                if (id != null) {
                    set.add(id);
                }
            }
        }
        if (primaryBranchId != null) {
            set.add(primaryBranchId);
        }
        return List.copyOf(set);
    }

    private UserProfile findUser(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(UserErrorCode.USER_NOT_FOUND));
    }

    private static String toLikePattern(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return "%" + value.trim().toLowerCase(Locale.ROOT) + "%";
    }

    private static String trimToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private static String normalizeRoleCode(String roleCode) {
        return (roleCode == null || roleCode.isBlank()) ? null : roleCode.trim().toUpperCase(Locale.ROOT);
    }
}
