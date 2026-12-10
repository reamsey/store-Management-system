package com.storesaas.platform.security;

import com.storesaas.platform.common.constant.PlatformConstants;
import com.storesaas.platform.common.context.TenantContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Populates {@link TenantContext} and logging MDC with {@code businessId} and {@code userId} from the authenticated JWT.
 */
public class TenantSecurityContextFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        CurrentUserProvider.getCurrentUser().ifPresent(user -> {
            if (user.businessId() != null) {
                TenantContext.setBusinessId(user.businessId());
            }
            if (user.userId() != null && !user.userId().isBlank()) {
                MDC.put(PlatformConstants.MDC_USER_ID, user.userId());
            }
        });
        try {
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
            MDC.remove(PlatformConstants.MDC_USER_ID);
        }
    }
}
