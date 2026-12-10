package com.storesaas.platform.web;

import com.storesaas.platform.common.constant.PlatformConstants;
import com.storesaas.platform.common.context.CorrelationIdContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ApiAndPageModelsTest {

    @AfterEach
    void tearDown() {
        CorrelationIdContext.clear();
    }

    @Test
    void buildsApiResponseWithCorrelationId() {
        CorrelationIdContext.setCorrelationId("corr-web-1");

        ApiResponse<String> response = ApiResponse.created("item-1");

        assertThat(response.success()).isTrue();
        assertThat(response.data()).isEqualTo("item-1");
        assertThat(response.message()).isEqualTo("Created");
        assertThat(response.correlationId()).isEqualTo("corr-web-1");
        assertThat(response.timestamp()).isNotNull();
    }

    @Test
    void computesPageResponseMetadata() {
        PageResponse<String> page = PageResponse.of(List.of("a", "b"), 0, 2, 5);

        assertThat(page.totalPages()).isEqualTo(3);
        assertThat(page.first()).isTrue();
        assertThat(page.last()).isFalse();
        assertThat(page.content()).containsExactly("a", "b");
    }

    @Test
    void clampsPageRequestParamsBounds() {
        PageRequestParams params = PageRequestParams.of(-3, 500, "  name ", null);

        assertThat(params.page()).isZero();
        assertThat(params.size()).isEqualTo(PlatformConstants.MAX_PAGE_SIZE);
        assertThat(params.sortBy()).isEqualTo("name");
        assertThat(params.direction()).isEqualTo(PageRequestParams.SortDirection.DESC);
    }
}
