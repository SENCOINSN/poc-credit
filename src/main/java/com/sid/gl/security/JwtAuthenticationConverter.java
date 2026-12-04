package com.sid.gl.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Extrait les rôles métier depuis realm_access + resource_access
 * (loan-cli / loan-frontend) pour alimenter hasRole(...).
 */
public class JwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private static final List<String> RESOURCE_CLIENTS = List.of("loan-cli", "loan-frontend");

    @Override
    public AbstractAuthenticationToken convert(Jwt source) {
        Set<GrantedAuthority> authorities = new HashSet<>();
        Collection<GrantedAuthority> scopes = new JwtGrantedAuthoritiesConverter().convert(source);
        if (scopes != null) {
            authorities.addAll(scopes);
        }
        authorities.addAll(extractRealmRoles(source));
        authorities.addAll(extractResourceRoles(source));
        return new JwtAuthenticationToken(source, authorities, getPrincipalName(source));
    }

    private String getPrincipalName(Jwt jwt) {
        String preferred = jwt.getClaimAsString("preferred_username");
        if (preferred != null && !preferred.isBlank()) {
            return preferred;
        }
        return jwt.getSubject();
    }

    private Collection<? extends GrantedAuthority> extractRealmRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        if (realmAccess == null || realmAccess.isEmpty()) {
            return Collections.emptySet();
        }
        Object rolesObj = realmAccess.get("roles");
        if (!(rolesObj instanceof List<?> roles)) {
            return Collections.emptySet();
        }
        return toAuthorities(roles);
    }

    private Collection<? extends GrantedAuthority> extractResourceRoles(Jwt jwt) {
        Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
        if (resourceAccess == null || resourceAccess.isEmpty()) {
            return Collections.emptySet();
        }
        Set<GrantedAuthority> authorities = new HashSet<>();
        for (String clientId : RESOURCE_CLIENTS) {
            Object clientAccess = resourceAccess.get(clientId);
            if (!(clientAccess instanceof Map<?, ?> clientMap)) {
                continue;
            }
            Object rolesObj = clientMap.get("roles");
            if (rolesObj instanceof List<?> roles) {
                authorities.addAll(toAuthorities(roles));
            }
        }
        return authorities;
    }

    private Collection<? extends GrantedAuthority> toAuthorities(List<?> roles) {
        return roles.stream()
                .filter(Objects::nonNull)
                .map(Object::toString)
                .map(role -> role.startsWith("ROLE_") ? role : "ROLE_" + role)
                .map(SimpleGrantedAuthority::new)
                .collect(java.util.stream.Collectors.toSet());
    }
}
