package com.sopgenerator.security;

import java.net.URI;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/**
 * Checks access tokens against the login server's signing keys, fetched directly from it
 * (issuer-uri + /protocol/openid-connect/certs).
 *
 * <p>Keycloak names the issuer after the address the browser used: http://localhost:5173/...,
 * http://localhost:8180/... or a shared tunnel link. All are the same realm and are signed with
 * the same keys, so the issuer is accepted when its path is this realm's path (e.g.
 * /realms/sop-generator), whatever the host. The signature is what proves the token is ours.
 * Audience and expiry are checked as before.
 */
@Configuration
@ConditionalOnProperty(name = "security.enabled", havingValue = "true", matchIfMissing = true)
public class JwtDecoderConfig {

    @Bean
    public JwtDecoder jwtDecoder(
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuerUri,
            @Value("${spring.security.oauth2.resourceserver.jwt.audiences:}") List<String> audiences) {
        String issuer = issuerUri.replaceAll("/+$", "");
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(issuer + "/protocol/openid-connect/certs").build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(),
                sameRealm(URI.create(issuer).getPath()),
                audience(audiences)));
        return decoder;
    }

    private static OAuth2TokenValidator<Jwt> sameRealm(String realmPath) {
        return jwt -> {
            String iss = jwt.getIssuer() == null ? "" : jwt.getIssuer().toString();
            String path = iss.isEmpty() ? "" : URI.create(iss).getPath().replaceAll("/+$", "");
            return path.equals(realmPath)
                    ? OAuth2TokenValidatorResult.success()
                    : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Token is from another realm: " + iss, null));
        };
    }

    private static OAuth2TokenValidator<Jwt> audience(List<String> audiences) {
        return jwt -> {
            List<String> wanted = audiences.stream().filter(a -> a != null && !a.isBlank()).toList();
            if (wanted.isEmpty() || jwt.getAudience().stream().anyMatch(wanted::contains)) {
                return OAuth2TokenValidatorResult.success();
            }
            return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Token is not for this API", null));
        };
    }
}
