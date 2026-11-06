package com.sopgenerator.security;

import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

/**
 * Logs why a request was refused before the normal 401/403 response is sent:
 * a missing, expired or invalid token (401), or a signed-in user without the needed role (403).
 * The token itself is never logged.
 */
final class SecurityLogging {

    private static final Logger log = LoggerFactory.getLogger(SecurityLogging.class);

    private SecurityLogging() {}

    static AuthenticationEntryPoint entryPoint() {
        BearerTokenAuthenticationEntryPoint delegate = new BearerTokenAuthenticationEntryPoint();
        return (request, response, ex) -> {
            log.warn("401 {} {}: {}", request.getMethod(), request.getRequestURI(), ex.getMessage());
            delegate.commence(request, response, ex);
        };
    }

    static AccessDeniedHandler accessDeniedHandler() {
        BearerTokenAccessDeniedHandler delegate = new BearerTokenAccessDeniedHandler();
        return (request, response, ex) -> {
            log.warn("403 {} {}: {} lacks the required role (has {})", request.getMethod(), request.getRequestURI(),
                    userName(), roles());
            delegate.handle(request, response, ex);
        };
    }

    private static String userName() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null ? "anonymous" : auth.getName();
    }

    private static String roles() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null ? "[]" : auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.joining(", ", "[", "]"));
    }
}
