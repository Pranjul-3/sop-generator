package com.sopgenerator.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;

class JwtDecoderConfigTest {

    @SuppressWarnings("unchecked")
    private OAuth2TokenValidator<Jwt> validator() throws Exception {
        NimbusJwtDecoder decoder = (NimbusJwtDecoder) new JwtDecoderConfig()
                .jwtDecoder("http://localhost:8180/realms/sop-generator", List.of("sop-api"));
        var field = NimbusJwtDecoder.class.getDeclaredField("jwtValidator");
        field.setAccessible(true);
        return (OAuth2TokenValidator<Jwt>) field.get(decoder);
    }

    private static Jwt token(String issuer, String audience) {
        return Jwt.withTokenValue("t").header("alg", "RS256")
                .issuer(issuer).audience(List.of(audience)).subject("u")
                .issuedAt(Instant.now().minusSeconds(10)).expiresAt(Instant.now().plusSeconds(300)).build();
    }

    @Test
    void acceptsTheRealmFromAnyAddress() throws Exception {
        var validator = validator();
        assertThat(validator.validate(token("http://localhost:8180/realms/sop-generator", "sop-api")).hasErrors()).isFalse();
        assertThat(validator.validate(token("http://localhost:5173/realms/sop-generator", "sop-api")).hasErrors()).isFalse();
        assertThat(validator.validate(token("https://abc-def.trycloudflare.com/realms/sop-generator", "sop-api")).hasErrors()).isFalse();
    }

    @Test
    void rejectsOtherRealmsAndOtherAudiences() throws Exception {
        var validator = validator();
        assertThat(validator.validate(token("http://localhost:8180/realms/master", "sop-api")).hasErrors()).isTrue();
        assertThat(validator.validate(token("http://localhost:8180/realms/sop-generator", "other-api")).hasErrors()).isTrue();
    }
}
