package com.sopgenerator.security;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Login settings. The login server (Keycloak now, Entra ID later) is configured under
 * {@code spring.security.oauth2.resourceserver.jwt}.
 *
 * @param enabled         turn login off only for local experiments
 * @param rolesClaim      dotted path to the roles list in the token (Keycloak: realm_access.roles, Entra: roles)
 * @param allowedRoles    roles that may use the API
 * @param swaggerClientId OAuth client used by the Swagger UI "Authorize" button
 * @param adminRole       role required for the admin API (user management)
 */
@ConfigurationProperties(prefix = "security")
public record SecurityProperties(
        boolean enabled, String rolesClaim, List<String> allowedRoles, String swaggerClientId, String adminRole) {

    public SecurityProperties {
        allowedRoles = allowedRoles == null ? List.of() : List.copyOf(allowedRoles);
        adminRole = adminRole == null || adminRole.isBlank() ? "sop-admin" : adminRole;
    }
}
