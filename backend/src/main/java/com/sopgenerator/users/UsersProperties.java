package com.sopgenerator.users;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "users")
public record UsersProperties(
        String keycloakUrl,
        String realm,
        String clientId,
        String clientSecret,
        String internalDomain,
        String authorRole,
        String adminRole,
        String approverRole,
        Duration timeout) {}
