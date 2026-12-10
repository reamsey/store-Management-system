package com.storesaas.accesscontrol.permission.api;

import java.util.UUID;

public final class PermissionDtos {

    private PermissionDtos() {
    }

    public record PermissionDto(
            UUID id,
            String code,
            String resource,
            String action,
            String description) {
    }
}
