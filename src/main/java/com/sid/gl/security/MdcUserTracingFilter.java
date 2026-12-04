package com.sid.gl.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.lang.NonNull;

import java.io.IOException;

public class MdcUserTracingFilter extends OncePerRequestFilter {
    public static final String MDC_USER_ID = "userId";
    public static final String MDC_USERNAME = "username";

    private final ConnectedUserProvider connectedUserProvider;

    public MdcUserTracingFilter(ConnectedUserProvider connectedUserProvider) {
        this.connectedUserProvider = connectedUserProvider;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {
        try {
            connectedUserProvider.current().ifPresent(u -> {
                if (u.subject() != null) {
                    MDC.put(MDC_USER_ID, u.subject());
                }
                if (u.preferredUsername() != null) {
                    MDC.put(MDC_USERNAME, u.preferredUsername());
                }
            });
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_USER_ID);
            MDC.remove(MDC_USERNAME);
        }
    }
}
