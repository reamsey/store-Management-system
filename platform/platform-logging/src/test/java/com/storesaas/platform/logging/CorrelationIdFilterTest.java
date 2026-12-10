package com.storesaas.platform.logging;

import com.storesaas.platform.common.constant.PlatformConstants;
import com.storesaas.platform.common.context.CorrelationIdContext;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @Test
    void propagatesIncomingCorrelationIdAndClearsMdc() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/products");
        request.addHeader(PlatformConstants.CORRELATION_ID_HEADER, "req-abc-123");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> insideFilter = new AtomicReference<>();

        MockFilterChain chain = new MockFilterChain() {
            @Override
            public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res) {
                insideFilter.set(CorrelationIdContext.getCorrelationId().orElse(null));
            }
        };

        filter.doFilter(request, response, chain);

        assertThat(insideFilter.get()).isEqualTo("req-abc-123");
        assertThat(response.getHeader(PlatformConstants.CORRELATION_ID_HEADER)).isEqualTo("req-abc-123");
        assertThat(CorrelationIdContext.getCorrelationId()).isEmpty();
    }

    @Test
    void generatesCorrelationIdWhenHeaderMissing() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/products");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        String header = response.getHeader(PlatformConstants.CORRELATION_ID_HEADER);
        assertThat(header).isNotBlank();
        assertThat(CorrelationIdContext.getCorrelationId()).isEmpty();
    }
}
