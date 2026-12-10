package com.storesaas.platform.security;

import com.storesaas.platform.common.constant.PlatformConstants;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Extracts Keycloak {@code realm_access.roles} from a {@link Jwt} and maps them to Spring Security {@code ROLE_*} authorities.
 */
public class KeycloakRealmRoleConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        Set<String> roles = extractRealmRoles(jwt);
        if (roles.isEmpty()) {
            return Collections.emptyList();
        }
        return roles.stream()
                .map(KeycloakRealmRoleConverter::toAuthority)
                .<GrantedAuthority>map(SimpleGrantedAuthority::new)
                .toList();
    }

    public static Set<String> extractRealmRoles(Jwt jwt) {
        if (jwt == null) {
            return Set.of();
        }
        Object realmAccessObj = jwt.getClaim(PlatformConstants.CLAIM_REALM_ACCESS);
        if (!(realmAccessObj instanceof Map<?, ?> realmAccess)) {
            return Set.of();
        }
        Object rolesObj = realmAccess.get(PlatformConstants.CLAIM_ROLES);
        if (!(rolesObj instanceof Collection<?> rawRoles)) {
            return Set.of();
        }
        Set<String> roles = new LinkedHashSet<>();
        for (Object item : rawRoles) {
            if (item instanceof String role && !role.isBlank()) {
                roles.add(role.trim());
            }
        }
        return Collections.unmodifiableSet(roles);
    }

    private static String toAuthority(String role) {
        String upper = role.toUpperCase();
        return upper.startsWith("ROLE_") ? upper : "ROLE_" + upper;
    }
}
