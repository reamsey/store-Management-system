package com.storesaas.platform.security;

import com.storesaas.platform.common.constant.PlatformConstants;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.exception.CommonErrorCode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CurrentUserProviderAndFilterTest {

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        TenantContext.clear();
        MDC.clear();
    }

    @Test
    void extractsCurrentUserAndAppliesTenantFilter() throws Exception {
        Jwt jwt = Jwt.withTokenValue("token-xyz")
                .header("alg", "RS256")
                .subject("user-42")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .claim("business_id", "biz-99")
                .claim("branch_ids", List.of("br-1", "br-2"))
                .claim("preferred_username", "sokha")
                .claim("email", "sokha@example.com")
                .claim("realm_access", Map.of("roles", List.of("store_owner")))
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

        CurrentUser user = CurrentUserProvider.requireCurrentUser();
        assertThat(user.userId()).isEqualTo("user-42");
        assertThat(user.businessId()).isEqualTo("biz-99");
        assertThat(user.branchIds()).containsExactly("br-1", "br-2");
        assertThat(user.hasRole("store_owner")).isTrue();
        assertThat(user.hasBranchAccess("br-2")).isTrue();
        assertThat(CurrentUserProvider.requireBusinessId()).isEqualTo("biz-99");

        TenantSecurityContextFilter filter = new TenantSecurityContextFilter();
        AtomicReference<String> observedTenant = new AtomicReference<>();
        AtomicReference<String> observedUserMdc = new AtomicReference<>();

        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), new MockFilterChain() {
            @Override
            public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res) {
                observedTenant.set(TenantContext.getBusinessId().orElse(null));
                observedUserMdc.set(MDC.get(PlatformConstants.MDC_USER_ID));
            }
        });

        assertThat(observedTenant.get()).isEqualTo("biz-99");
        assertThat(observedUserMdc.get()).isEqualTo("user-42");
        assertThat(TenantContext.getBusinessId()).isEmpty();
        assertThat(MDC.get(PlatformConstants.MDC_USER_ID)).isNull();
    }

    @Test
    void throwsWhenUnauthenticatedOrMissingBusinessId() {
        assertThatThrownBy(CurrentUserProvider::requireCurrentUser)
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(CommonErrorCode.UNAUTHORIZED);

        Jwt jwtWithoutBusiness = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("user-1")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwtWithoutBusiness));

        assertThatThrownBy(CurrentUserProvider::requireBusinessId)
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(CommonErrorCode.TENANT_CONTEXT_MISSING);
    }
}
