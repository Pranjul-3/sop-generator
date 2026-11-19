package com.sopgenerator.security;

import com.sopgenerator.logging.UserLogFilter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Stateless API security: every /api call needs a valid access token (JWT) from the login
 * server, carrying one of the allowed roles. Health and API docs stay public.
 */
@Configuration
public class SecurityConfig {

    private static final String[] PUBLIC_PATHS = {
        "/actuator/health", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**"
    };

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityProperties properties) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        if (!properties.enabled()) {
            http.authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
            return http.build();
        }

        String[] roles = properties.allowedRoles().toArray(String[]::new);
        http.authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_PATHS).permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/v1/admin/**").hasRole(properties.adminRole())
                        .requestMatchers("/api/v1/sop/**").hasAnyRole(properties.authorRoles().toArray(String[]::new))
                        .requestMatchers("/api/**").hasAnyRole(roles)
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter(properties)))
                        .authenticationEntryPoint(SecurityLogging.entryPoint())
                        .accessDeniedHandler(SecurityLogging.accessDeniedHandler()))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(SecurityLogging.entryPoint())
                        .accessDeniedHandler(SecurityLogging.accessDeniedHandler()))
                .addFilterAfter(new UserLogFilter(), BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    private static JwtAuthenticationConverter jwtAuthenticationConverter(SecurityProperties properties) {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new TokenRolesConverter(properties.rolesClaim()));
        converter.setPrincipalClaimName("email");
        return converter;
    }
}
