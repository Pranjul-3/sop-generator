package com.sopgenerator.logging;

import com.sopgenerator.config.AiProperties;
import com.sopgenerator.config.ExportProperties;
import com.sopgenerator.config.LearnProperties;
import com.sopgenerator.security.SecurityProperties;
import com.sopgenerator.users.UsersProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Logs the active setup once at startup, so a log file shows which AI provider, services and
 * settings were in use. Secrets are reported only as "set" or "NOT SET".
 */
@Component
public class StartupSummary {

    private static final Logger log = LoggerFactory.getLogger(StartupSummary.class);

    private final AiProperties ai;
    private final LearnProperties learn;
    private final ExportProperties export;
    private final SecurityProperties security;
    private final UsersProperties users;
    private final String logDir;
    private final String logLevel;
    private final String databaseUrl;

    public StartupSummary(AiProperties ai, LearnProperties learn, ExportProperties export, SecurityProperties security,
                          UsersProperties users, @Value("${app-logging.dir:logs}") String logDir,
                          @Value("${logging.level.com.sopgenerator:INFO}") String logLevel,
                          @Value("${spring.datasource.url:}") String databaseUrl) {
        this.ai = ai;
        this.learn = learn;
        this.export = export;
        this.security = security;
        this.users = users;
        this.logDir = logDir;
        this.logLevel = logLevel;
        this.databaseUrl = databaseUrl;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void logSummary() {
        log.info("SOP Generator ready | AI provider={} model={} timeout={}s", ai.provider(), aiModel(), ai.timeout().toSeconds());
        log.info("Services | Learn={} | Gotenberg={} | Keycloak={} realm={} adminClientSecret={}",
                learn.mcpUrl(), export.gotenbergUrl(), users.keycloakUrl(), users.realm(), isSet(users.clientSecret()));
        log.info("Database | {}", databaseUrl);
        log.info("Security | login required={} admin role={} | Logs | level={} dir={}",
                security.enabled(), security.adminRole(), logLevel, logDir);
        if (!security.enabled()) {
            log.warn("Security is OFF: every API call is allowed without sign-in. Use this for local testing only.");
        }
    }

    private String aiModel() {
        return switch (ai.provider() == null ? "" : ai.provider()) {
            case "claude-cli" -> ai.claudeCli() == null ? "?" : ai.claudeCli().model();
            case "anthropic-api" -> ai.anthropic() == null ? "?" : ai.anthropic().model() + " (key " + isSet(ai.anthropic().apiKey()) + ")";
            case "openai-compatible" -> ai.openaiCompatible() == null ? "?"
                    : ai.openaiCompatible().modelsInOrder() + " (key " + isSet(ai.openaiCompatible().apiKey()) + ")";
            default -> "?";
        };
    }

    private static String isSet(String secret) {
        return secret == null || secret.isBlank() ? "NOT SET" : "set";
    }
}
