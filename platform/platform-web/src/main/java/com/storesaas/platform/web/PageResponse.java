package com.storesaas.platform.web;

import java.util.List;

/**
 * Standard paginated collection response DTO.
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last) {

    public PageResponse {
        content = content == null ? List.of() : List.copyOf(content);
    }

    public static <T> PageResponse<T> of(List<T> content, int page, int size, long totalElements) {
        int safeSize = Math.max(1, size);
        int safePage = Math.max(0, page);
        int totalPages = totalElements <= 0 ? 0 : (int) Math.ceil((double) totalElements / safeSize);
        boolean first = safePage == 0;
        boolean last = totalPages == 0 || safePage >= totalPages - 1;
        return new PageResponse<>(content, safePage, safeSize, Math.max(0, totalElements), totalPages, first, last);
    }
}
