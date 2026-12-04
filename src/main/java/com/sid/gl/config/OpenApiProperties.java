package com.sid.gl.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "openapi")
public class OpenApiProperties {

    private String title = "POC Credit API";
    private String description = "API de gestion du workflow de demande de crédit";
    private String version = "1.0.0";
    private Keycloak keycloak = new Keycloak();

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public Keycloak getKeycloak() {
        return keycloak;
    }

    public void setKeycloak(Keycloak keycloak) {
        this.keycloak = keycloak;
    }

    public static class Keycloak {
        private String authServerUrl = "http://localhost:8080";
        private String realm = "loan";
        private String clientId = "loan-cli";

        public String getAuthServerUrl() {
            return authServerUrl;
        }

        public void setAuthServerUrl(String authServerUrl) {
            this.authServerUrl = authServerUrl;
        }

        public String getRealm() {
            return realm;
        }

        public void setRealm(String realm) {
            this.realm = realm;
        }

        public String getClientId() {
            return clientId;
        }

        public void setClientId(String clientId) {
            this.clientId = clientId;
        }

        public String authorizationUrl() {
            return authServerUrl + "/realms/" + realm + "/protocol/openid-connect/auth";
        }

        public String tokenUrl() {
            return authServerUrl + "/realms/" + realm + "/protocol/openid-connect/token";
        }
    }
}
