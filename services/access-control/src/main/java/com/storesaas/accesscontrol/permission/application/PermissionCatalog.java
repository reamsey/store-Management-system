package com.storesaas.accesscontrol.permission.application;

import com.storesaas.accesscontrol.permission.domain.Permission;
import com.storesaas.accesscontrol.permission.domain.PermissionRepository;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.accesscontrol.common.domain.AccessControlErrorCode;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Canonical catalog of platform permissions aligned with Flyway V1 seed data.
 */
@Component
public class PermissionCatalog {

    public record PermissionDefinition(String code, String resource, String action, String description) {
    }

    public static final List<PermissionDefinition> DEFINITIONS = List.of(
            new PermissionDefinition("business:read", "business", "read", "View business profile and settings"),
            new PermissionDefinition("business:write", "business", "write", "Update business profile and settings"),
            new PermissionDefinition("branch:read", "branch", "read", "View store branches"),
            new PermissionDefinition("branch:write", "branch", "write", "Create and update store branches"),
            new PermissionDefinition("user:read", "user", "read", "View staff profiles"),
            new PermissionDefinition("user:write", "user", "write", "Create, update, enable, and disable staff accounts"),
            new PermissionDefinition("role:read", "role", "read", "View roles and staff role assignments"),
            new PermissionDefinition("role:write", "role", "write", "Create custom roles and manage role assignments"),
            new PermissionDefinition("subscription:read", "subscription", "read", "View SaaS plan and subscription status"),
            new PermissionDefinition("subscription:write", "subscription", "write", "Manage SaaS plan and billing changes"),
            new PermissionDefinition("reference:read", "reference", "read", "Read currencies, units, and exchange rates"),
            new PermissionDefinition("reference:write", "reference", "write", "Manage business exchange rates"),
            new PermissionDefinition("media:read", "media", "read", "View and download media assets"),
            new PermissionDefinition("media:write", "media", "write", "Upload and delete media assets"),
            new PermissionDefinition("product:read", "product", "read", "View product catalog, categories, brands, and prices"),
            new PermissionDefinition("product:write", "product", "write", "Create, update, and archive products"),
            new PermissionDefinition("partner:read", "partner", "read", "View suppliers and customers"),
            new PermissionDefinition("partner:write", "partner", "write", "Create and update suppliers and customers"),
            new PermissionDefinition("purchase:read", "purchase", "read", "View purchase orders and goods receipts"),
            new PermissionDefinition("purchase:write", "purchase", "write", "Create, approve, and receive purchase orders"),
            new PermissionDefinition("inventory:read", "inventory", "read", "View stock balances and stock movements"),
            new PermissionDefinition("inventory:write", "inventory", "write", "Adjust, transfer, and count warehouse stock"),
            new PermissionDefinition("sales:read", "sales", "read", "View sales orders, receipts, and shifts"),
            new PermissionDefinition("sales:write", "sales", "write", "Operate POS checkout, shifts, and returns"),
            new PermissionDefinition("payment:read", "payment", "read", "View customer and supplier payment records"),
            new PermissionDefinition("payment:write", "payment", "write", "Record payments and process refunds"),
            new PermissionDefinition("report:read", "report", "read", "View sales, inventory, and financial reports"),
            new PermissionDefinition("setting:write", "setting", "write", "Manage business receipt and threshold settings")
    );

    public static final List<String> ALL_CODES = DEFINITIONS.stream()
            .map(PermissionDefinition::code)
            .toList();

    private final PermissionRepository permissionRepository;

    public PermissionCatalog(PermissionRepository permissionRepository) {
        this.permissionRepository = permissionRepository;
    }

    @Transactional
    public List<Permission> ensureAllSeeded() {
        List<Permission> existing = permissionRepository.findAllByOrderByCodeAsc();
        if (existing.size() >= DEFINITIONS.size()) {
            return existing;
        }
        Map<String, Permission> byCode = new LinkedHashMap<>();
        existing.forEach(p -> byCode.put(p.getCode(), p));
        for (PermissionDefinition def : DEFINITIONS) {
            if (!byCode.containsKey(def.code())) {
                Permission entity = new Permission();
                entity.setCode(def.code());
                entity.setResource(def.resource());
                entity.setAction(def.action());
                entity.setDescription(def.description());
                permissionRepository.save(entity);
            }
        }
        return permissionRepository.findAllByOrderByCodeAsc();
    }

    @Transactional
    public Set<Permission> resolvePermissions(Collection<String> requestedCodes) {
        if (requestedCodes == null || requestedCodes.isEmpty()) {
            return Set.of();
        }
        ensureAllSeeded();
        Set<String> normalized = new LinkedHashSet<>();
        for (String code : requestedCodes) {
            if (code != null && !code.isBlank()) {
                normalized.add(code.trim().toLowerCase(Locale.ROOT));
            }
        }
        List<Permission> found = permissionRepository.findByCodeIn(normalized);
        if (found.size() != normalized.size()) {
            Set<String> foundCodes = found.stream().map(Permission::getCode).collect(java.util.stream.Collectors.toSet());
            List<String> missing = normalized.stream().filter(c -> !foundCodes.contains(c)).sorted().toList();
            throw new BusinessException(
                    AccessControlErrorCode.PERMISSION_NOT_FOUND,
                    "Unknown permission codes: " + String.join(", ", missing));
        }
        return new LinkedHashSet<>(found);
    }
}
