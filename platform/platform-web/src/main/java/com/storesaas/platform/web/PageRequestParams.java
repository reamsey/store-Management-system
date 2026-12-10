package com.storesaas.platform.web;

import com.storesaas.platform.common.constant.PlatformConstants;

/**
 * Normalized pagination and sorting request parameters with clamped page size bounds.
 */
public record PageRequestParams(
        int page,
        int size,
        String sortBy,
        SortDirection direction) {

    public PageRequestParams {
        page = Math.max(PlatformConstants.DEFAULT_PAGE, page);
        size = size <= 0
                ? PlatformConstants.DEFAULT_PAGE_SIZE
                : Math.min(size, PlatformConstants.MAX_PAGE_SIZE);
        sortBy = (sortBy == null || sortBy.isBlank()) ? "createdAt" : sortBy.trim();
        direction = direction == null ? SortDirection.DESC : direction;
    }

    public static PageRequestParams defaults() {
        return new PageRequestParams(
                PlatformConstants.DEFAULT_PAGE,
                PlatformConstants.DEFAULT_PAGE_SIZE,
                "createdAt",
                SortDirection.DESC);
    }

    public static PageRequestParams of(Integer page, Integer size, String sortBy, SortDirection direction) {
        return new PageRequestParams(
                page != null ? page : PlatformConstants.DEFAULT_PAGE,
                size != null ? size : PlatformConstants.DEFAULT_PAGE_SIZE,
                sortBy,
                direction);
    }

    public enum SortDirection {
        ASC,
        DESC
    }
}
