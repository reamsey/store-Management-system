package com.storesaas.platform.security;

import com.storesaas.platform.common.constant.PlatformConstants;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.exception.CommonErrorCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Helper to resolve the authenticated {@link CurrentUser} and tenant {@code business_id} from SecurityContext JWT claims.
 */
public final class CurrentUserProvider {

    private CurrentUserProvider() {
    }

    public static Optional<CurrentUser> getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwtAuth) {
            return Optional.of(fromJwt(jwtAuth.getToken()));
        }
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            return Optional.of(fromJwt(jwt));
        }
        return Optional.empty();
    }

    public static CurrentUser requireCurrentUser() {
        return getCurrentUser()
                .orElseThrow(() -> new BusinessException(CommonErrorCode.UNAUTHORIZED, "Authenticated JWT is required"));
    }

    public static String requireBusinessId() {
        CurrentUser user = requireCurrentUser();
        if (user.businessId() == null || user.businessId().isBlank()) {
            throw new BusinessException(
                    CommonErrorCode.TENANT_CONTEXT_MISSING,
                    "JWT claim 'business_id' is missing");
        }
        return user.businessId();
    }

    public static CurrentUser fromJwt(Jwt jwt) {
        String userId = jwt.getSubject();
        String businessId = extractStringClaim(jwt, PlatformConstants.CLAIM_BUSINESS_ID);
        List<String> branchIds = extractStringListClaim(jwt, PlatformConstants.CLAIM_BRANCH_IDS);
        Set<String> roles = KeycloakRealmRoleConverter.extractRealmRoles(jwt);
        String username = extractStringClaim(jwt, PlatformConstants.CLAIM_PREFERRED_USERNAME);
        String email = extractStringClaim(jwt, PlatformConstants.CLAIM_EMAIL);
        return new CurrentUser(userId, businessId, branchIds, roles, username, email);
    }

    private static String extractStringClaim(Jwt jwt, String claimName) {
        Object value = jwt.getClaim(claimName);
        if (value instanceof String str && !str.isBlank()) {
            return str.trim();
        }
        return null;
    }

    private static List<String> extractStringListClaim(Jwt jwt, String claimName) {
        Object value = jwt.getClaim(claimName);
        if (value instanceof Collection<?> items) {
            return items.stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .map(String::trim)
                    .filter(s -> !s.isBlank())
                    .toList();
        }
        if (value instanceof String single && !single.isBlank()) {
            return List.of(single.trim());
        }
        return List.of();
    }
}
