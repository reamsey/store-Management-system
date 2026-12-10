package com.storesaas.platform.common.context;

import com.storesaas.platform.common.constant.PlatformConstants;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TenantContextTest {

    @AfterEach
    void tearDown() {
        TenantContext.clear();
        CorrelationIdContext.clear();
    }

    @Test
    void setsRestoresAndClearsTenantScope() {
        TenantContext.setBusinessId("biz-1");
        assertThat(TenantContext.requireBusinessId()).isEqualTo("biz-1");
        assertThat(MDC.get(PlatformConstants.MDC_BUSINESS_ID)).isEqualTo("biz-1");

        try (var _ = TenantContext.openScope("biz-2")) {
            assertThat(TenantContext.requireBusinessId()).isEqualTo("biz-2");
        }

        assertThat(TenantContext.requireBusinessId()).isEqualTo("biz-1");
        TenantContext.clear();
        assertThat(TenantContext.getBusinessId()).isEmpty();
        assertThat(MDC.get(PlatformConstants.MDC_BUSINESS_ID)).isNull();
    }

    @Test
    void throwsWhenTenantMissing() {
        assertThatThrownBy(TenantContext::requireBusinessId)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void generatesAndClearsCorrelationId() {
        String generated = CorrelationIdContext.getOrGenerateCorrelationId();
        assertThat(generated).isNotBlank();
        assertThat(CorrelationIdContext.getCorrelationId()).contains(generated);

        CorrelationIdContext.clear();
        assertThat(CorrelationIdContext.getCorrelationId()).isEmpty();
    }
}
