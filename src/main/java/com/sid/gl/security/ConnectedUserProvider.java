package com.sid.gl.security;


import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class ConnectedUserProvider {
    public Optional<ConnectedUser> current() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwtAuth)) {
            return Optional.empty();
        }
        Jwt jwt = jwtAuth.getToken();
        String subject = jwt.getSubject();
        String preferredUsername = jwt.getClaimAsString("preferred_username");
        String email = jwt.getClaimAsString("email");
        return Optional.of(new ConnectedUser(subject, preferredUsername, email, jwt));
    }

    /** Pour préfixer des logs sans Optional. */
    public String traceLabel() {
        return current().map(ConnectedUser::traceLabel).orElse("anonymous");
    }
}
