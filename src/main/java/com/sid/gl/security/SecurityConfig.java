package com.sid.gl.security;


import com.sid.gl.LoanApiPath;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.Arrays;
import java.util.Collections;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public MdcUserTracingFilter mdcUserTracingFilter(ConnectedUserProvider connectedUserProvider) {
        return new MdcUserTracingFilter(connectedUserProvider);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, MdcUserTracingFilter mdcUserTracingFilter) throws Exception {
        http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(req -> req
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.POST, LoanApiPath.SIMULATE).permitAll()
                        .requestMatchers(
                                "/v3/api-docs/**",
                                "/v3/api-docs.yaml",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/swagger-ui/index.html",
                                "/webjars/**"
                        )
                        .permitAll()
                        /* Création / brouillon / soumission */
                        .requestMatchers(HttpMethod.POST, LoanApiPath.CREATE, LoanApiPath.CREATE_DRAFT)
                        .hasAnyRole(
                                SecurityRoles.CLIENT,
                                SecurityRoles.KYC,
                                SecurityRoles.ADVISOR,
                                SecurityRoles.MANAGER
                        )
                        .requestMatchers(HttpMethod.POST, LoanApiPath.SUBMIT_DRAFT_PATTERN)
                        .hasAnyRole(
                                SecurityRoles.CLIENT,
                                SecurityRoles.KYC,
                                SecurityRoles.ADVISOR,
                                SecurityRoles.MANAGER
                        )
                        /* Listes demandes */
                        .requestMatchers(HttpMethod.GET, LoanApiPath.LIST, LoanApiPath.MY_LIST)
                        .hasAnyRole(
                                SecurityRoles.CLIENT,
                                SecurityRoles.KYC,
                                SecurityRoles.ADVISOR,
                                SecurityRoles.MANAGER,
                                SecurityRoles.ADMIN
                        )
                        .requestMatchers(HttpMethod.GET, LoanApiPath.BY_REFERENCE_PATTERN)
                        .hasAnyRole(
                                SecurityRoles.CLIENT,
                                SecurityRoles.KYC,
                                SecurityRoles.ADVISOR,
                                SecurityRoles.MANAGER,
                                SecurityRoles.ADMIN
                        )
                        /* Documents justificatifs */
                        .requestMatchers(HttpMethod.POST, LoanApiPath.DOCUMENTS_PATTERN)
                        .hasAnyRole(
                                SecurityRoles.CLIENT,
                                SecurityRoles.KYC,
                                SecurityRoles.ADVISOR,
                                SecurityRoles.MANAGER
                        )
                        .requestMatchers(HttpMethod.GET, LoanApiPath.DOCUMENTS_PATTERN)
                        .hasAnyRole(
                                SecurityRoles.CLIENT,
                                SecurityRoles.KYC,
                                SecurityRoles.ADVISOR,
                                SecurityRoles.MANAGER,
                                SecurityRoles.ADMIN
                        )
                        .requestMatchers(HttpMethod.GET, LoanApiPath.DOCUMENT_BY_ID_PATTERN)
                        .hasAnyRole(
                                SecurityRoles.CLIENT,
                                SecurityRoles.KYC,
                                SecurityRoles.ADVISOR,
                                SecurityRoles.MANAGER,
                                SecurityRoles.ADMIN
                        )
                        .requestMatchers(HttpMethod.GET, LoanApiPath.DOCUMENT_DOWNLOAD_PATTERN)
                        .hasAnyRole(
                                SecurityRoles.CLIENT,
                                SecurityRoles.KYC,
                                SecurityRoles.ADVISOR,
                                SecurityRoles.MANAGER,
                                SecurityRoles.ADMIN
                        )
                        .requestMatchers(HttpMethod.DELETE, LoanApiPath.DOCUMENT_BY_ID_PATTERN)
                        .hasAnyRole(
                                SecurityRoles.CLIENT,
                                SecurityRoles.ADVISOR,
                                SecurityRoles.MANAGER,
                                SecurityRoles.ADMIN
                        )
                        /* Workflow */
                        .requestMatchers(HttpMethod.POST, LoanApiPath.START_WORKFLOW_PATTERN)
                        .hasAnyRole(SecurityRoles.KYC, SecurityRoles.ADVISOR, SecurityRoles.MANAGER)
                        .requestMatchers(HttpMethod.POST, LoanApiPath.KYC_DECISION_PATTERN)
                        .hasRole(SecurityRoles.KYC)
                        .requestMatchers(HttpMethod.POST, LoanApiPath.DOCUMENTS_COMPLETED_PATTERN)
                        .hasAnyRole(
                                SecurityRoles.CLIENT,
                                SecurityRoles.KYC,
                                SecurityRoles.ADVISOR,
                                SecurityRoles.MANAGER
                        )
                        .requestMatchers(HttpMethod.POST, LoanApiPath.ADVISOR_SCORE_PATTERN)
                        .hasRole(SecurityRoles.ADVISOR)
                        .requestMatchers(HttpMethod.POST, LoanApiPath.ADVISOR_DECISION_PATTERN)
                        .hasRole(SecurityRoles.ADVISOR)
                        .requestMatchers(HttpMethod.POST, LoanApiPath.MANAGER_DECISION_PATTERN)
                        .hasRole(SecurityRoles.MANAGER)
                        .requestMatchers(HttpMethod.POST, LoanApiPath.REJECT_PATTERN)
                        .hasAnyRole(SecurityRoles.KYC, SecurityRoles.ADVISOR, SecurityRoles.MANAGER)
                        .requestMatchers(HttpMethod.GET, LoanApiPath.CONTRACT_PATTERN, LoanApiPath.CONTRACT_PDF_PATTERN)
                        .hasAnyRole(
                                SecurityRoles.CLIENT,
                                SecurityRoles.KYC,
                                SecurityRoles.ADVISOR,
                                SecurityRoles.MANAGER,
                                SecurityRoles.ADMIN
                        )
                        .requestMatchers(HttpMethod.POST, LoanApiPath.CONTRACT_SIGNED_PATTERN)
                        .hasAnyRole(
                                SecurityRoles.CLIENT,
                                SecurityRoles.KYC,
                                SecurityRoles.ADVISOR,
                                SecurityRoles.MANAGER
                        )
                        .requestMatchers(HttpMethod.GET, LoanApiPath.STATUS_PATTERN)
                        .hasAnyRole(
                                SecurityRoles.CLIENT,
                                SecurityRoles.KYC,
                                SecurityRoles.ADVISOR,
                                SecurityRoles.MANAGER,
                                SecurityRoles.ADMIN
                        )
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(token ->
                        token.jwt(jwt -> jwt.jwtAuthenticationConverter(new com.sid.gl.security.JwtAuthenticationConverter())));
        http.addFilterAfter(mdcUserTracingFilter, BearerTokenAuthenticationFilter.class);

        return http.build();
    }


    @Bean
    public CorsFilter corsFilter() {
        final UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        final CorsConfiguration config = new CorsConfiguration();
        config.setAllowCredentials(true);
        config.setAllowedOrigins(Collections.singletonList("http://localhost:4200"));
        config.setAllowedHeaders(Arrays.asList(
                HttpHeaders.ORIGIN,
                HttpHeaders.CONTENT_TYPE,
                HttpHeaders.ACCEPT,
                HttpHeaders.AUTHORIZATION,
                "X-XSRF-TOKEN",
                "X-Requested-With"
        ));
        config.setAllowedMethods(Arrays.asList(
                "GET",
                "POST",
                "DELETE",
                "PUT",
                "PATCH",
                "OPTIONS"
        ));
        config.setMaxAge(3600L);
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);

    }
}
