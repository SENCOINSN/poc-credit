package com.sid.gl.security;

import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Set<String> currentRoles() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return Set.of();
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(role -> role.startsWith("ROLE_") ? role.substring(5) : role)
                .collect(Collectors.toSet());
    }

    public static boolean hasRole(String role) {
        return currentRoles().contains(role);
    }

    public static boolean isClientOnly() {
        Set<String> roles = currentRoles();
        return roles.contains(SecurityRoles.CLIENT)
                && !roles.contains(SecurityRoles.KYC)
                && !roles.contains(SecurityRoles.ADVISOR)
                && !roles.contains(SecurityRoles.MANAGER);
    }
}
