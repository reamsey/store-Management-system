package com.storesaas.referencedata.common.application;

import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.function.Function;

/**
 * Shared conversion helpers between {@link PageRequestParams}/{@link PageResponse} and Spring Data paging.
 */
public final class PaginationSupport {

    private PaginationSupport() {
    }

    public static Pageable toPageable(PageRequestParams params, String defaultSortBy) {
        PageRequestParams resolved = params == null
                ? PageRequestParams.of(null, null, defaultSortBy, PageRequestParams.SortDirection.DESC)
                : params;
        Sort.Direction direction = resolved.direction() == PageRequestParams.SortDirection.ASC
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        return PageRequest.of(resolved.page(), resolved.size(), Sort.by(direction, resolved.sortBy()));
    }

    public static <E, D> PageResponse<D> toPageResponse(Page<E> page, Function<E, D> mapper) {
        return PageResponse.of(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements());
    }
}
