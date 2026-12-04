package com.sid.gl.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

@Configuration
@EnableConfigurationProperties(OpenApiProperties.class)
public class OpenApiConfig {
    @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}")
    private String issuerUri;

    /**
     * Optional override when the token endpoint is not under the issuer URL (Keycloak default:
     * {@code {issuer}/protocol/openid-connect/token}).
     */
    @Value("${springdoc.oauth2.token-url:}")
    private String tokenUrlOverride;

    @Bean
    public OpenAPI customOpenAPI() {
        String tokenUrl = resolveTokenUrl();
        Scopes scopes = oauthScopes();

        OAuthFlow passwordFlow = new OAuthFlow()
                .tokenUrl(tokenUrl)
                .scopes(scopes);

        OAuthFlow clientCredentialsFlow = new OAuthFlow()
                .tokenUrl(tokenUrl)
                .scopes(scopes);

        OAuthFlows flows = new OAuthFlows()
                .password(passwordFlow)
                .clientCredentials(clientCredentialsFlow);

        return new OpenAPI()
                .info(new Info()
                        .title("API credit banking")
                        .version("1")
                        .description(
                                "Auth Keycloak : deux flux OAuth2 sur le même endpoint token — "
                                + "**Password** (client_id, client_secret, username, password) pour un utilisateur, "
                                + "**Client credentials** (client_id, client_secret seuls) pour du machine-to-machine. "
                                + "Ou coller un JWT dans Bearer."))
                .components(new Components()
                        .addSecuritySchemes("oauth2", new SecurityScheme()
                                .type(SecurityScheme.Type.OAUTH2)
                                .flows(flows)
                                .description(
                                        "Keycloak — même URL token pour les deux grants.\n"
                                        + "- **Password** : sécuriser le client (Direct Access Grants / Resource Owner activés dans Keycloak).\n"
                                        + "- **Client credentials** : client confidentiel M2M.\n"
                                        + "Le token obtenu est un Bearer JWT."))
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("JWT déjà obtenu (coller le access_token).")))
                .addSecurityItem(new SecurityRequirement().addList("oauth2"))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }

    private String resolveTokenUrl() {
        if (StringUtils.hasText(tokenUrlOverride)) {
            return tokenUrlOverride.trim();
        }
        return issuerUri.replaceAll("/+$", "") + "/protocol/openid-connect/token";
    }

    private Scopes oauthScopes() {
        return new Scopes()
                .addString("openid", "OpenID Connect")
                .addString("profile", "Profil utilisateur");
    }
}
