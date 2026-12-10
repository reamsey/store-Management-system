package com.storesaas.accesscontrol.role.application;

import com.storesaas.accesscontrol.permission.application.PermissionCatalog;

import java.util.List;

/**
 * Default per-business role templates seeded upon business creation.
 */
public final class DefaultRoleCatalog {

    public record RoleTemplate(String code, String name, String description, List<String> permissionCodes) {
    }

    public static final String ROLE_OWNER = "OWNER";
    public static final String ROLE_MANAGER = "MANAGER";
    public static final String ROLE_CASHIER = "CASHIER";
    public static final String ROLE_STOCK_KEEPER = "STOCK_KEEPER";
    public static final String ROLE_ACCOUNTANT = "ACCOUNTANT";

    public static final List<RoleTemplate> DEFAULT_ROLES = List.of(
            new RoleTemplate(
                    ROLE_OWNER,
                    "Owner",
                    "Store business owner with full business access",
                    PermissionCatalog.ALL_CODES),
            new RoleTemplate(
                    ROLE_MANAGER,
                    "Manager",
                    "Store or branch manager handling operations and staff",
                    List.of(
                            "business:read", "branch:read",
                            "user:read", "user:write", "role:read",
                            "subscription:read", "reference:read",
                            "media:read", "media:write",
                            "product:read", "product:write",
                            "partner:read", "partner:write",
                            "purchase:read", "purchase:write",
                            "inventory:read", "inventory:write",
                            "sales:read", "sales:write",
                            "payment:read", "payment:write",
                            "report:read", "setting:write"
                    )),
            new RoleTemplate(
                    ROLE_CASHIER,
                    "Cashier",
                    "POS cashier operator for checkout, customers, and payments",
                    List.of(
                            "branch:read", "reference:read", "media:read",
                            "product:read", "partner:read", "partner:write",
                            "inventory:read", "sales:read", "sales:write",
                            "payment:read", "payment:write"
                    )),
            new RoleTemplate(
                    ROLE_STOCK_KEEPER,
                    "Stock Keeper",
                    "Warehouse and inventory specialist for receiving and stock control",
                    List.of(
                            "branch:read", "reference:read", "media:read", "media:write",
                            "product:read", "product:write", "partner:read",
                            "purchase:read", "purchase:write",
                            "inventory:read", "inventory:write"
                    )),
            new RoleTemplate(
                    ROLE_ACCOUNTANT,
                    "Accountant",
                    "Finance and reporting specialist",
                    List.of(
                            "business:read", "branch:read", "subscription:read", "reference:read",
                            "product:read", "partner:read", "purchase:read", "inventory:read",
                            "sales:read", "payment:read", "payment:write", "report:read"
                    ))
    );

    private DefaultRoleCatalog() {
    }
}
