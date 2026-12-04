package com.sid.gl.security;

import org.springframework.security.oauth2.jwt.Jwt;

public record ConnectedUser(
        String subject,
        String preferredUsername,
        String email,
        Jwt jwt
) {
    /** Libellé stable pour logs / corrélation (MDC, traces). */
    public String traceLabel() {
        if (preferredUsername != null && !preferredUsername.isBlank()) {
            return preferredUsername;
        }
        return subject != null ? subject : "unknown";
    }

}
