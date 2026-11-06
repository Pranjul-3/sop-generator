package com.sopgenerator.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String SCHEME = "login";

    /** Swagger's "Authorize" button signs in through the same login server as the web app (OIDC discovery). */
    @Bean
    public OpenAPI sopGeneratorOpenApi(
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuerUri) {
        SecurityScheme login = new SecurityScheme()
                .type(SecurityScheme.Type.OPENIDCONNECT)
                .openIdConnectUrl(issuerUri + "/.well-known/openid-configuration");
        return new OpenAPI()
                .info(new Info()
                        .title("SOP Generator API")
                        .version("v1")
                        .description("Generates Standard Operating Procedures from Microsoft Learn content "
                                + "and exports them as DOCX or PDF using the SOP template. "
                                + "Click Authorize and sign in to try the endpoints."))
                .components(new Components().addSecuritySchemes(SCHEME, login))
                .addSecurityItem(new SecurityRequirement().addList(SCHEME));
    }
}
