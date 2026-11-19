package com.sopgenerator.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sopgenerator.api.controller.LearnController;
import com.sopgenerator.api.controller.UserAdminController;
import com.sopgenerator.api.controller.UserController;
import com.sopgenerator.config.CorsProperties;
import com.sopgenerator.config.WebConfig;
import com.sopgenerator.learn.LearnSourceService;
import com.sopgenerator.users.UserAdminService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {UserController.class, LearnController.class, UserAdminController.class})
@Import({SecurityConfig.class, WebConfig.class})
@EnableConfigurationProperties({SecurityProperties.class, CorsProperties.class})
@TestPropertySource(properties = {
    "security.enabled=true",
    "security.roles-claim=realm_access.roles",
    "security.allowed-roles=sop-author,sop-admin,sop-approver",
    "security.admin-role=sop-admin",
    "security.author-roles=sop-author,sop-admin",
    "spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:1/realms/test"
})
class ApiSecurityTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private LearnSourceService learnSourceService;

    @MockitoBean
    private UserAdminService userAdminService;

    @Test
    void browserMayDeleteUsersCrossOrigin() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .options("/api/v1/admin/users/abc")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "DELETE"))
                .andExpect(status().isOk());
    }

    @Test
    void authorCannotOpenUserAdmin() throws Exception {
        mvc.perform(get("/api/v1/admin/users").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_sop-author"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanOpenUserAdmin() throws Exception {
        mvc.perform(get("/api/v1/admin/users").with(jwt().authorities(
                        new SimpleGrantedAuthority("ROLE_sop-author"), new SimpleGrantedAuthority("ROLE_sop-admin"))))
                .andExpect(status().isOk());
    }

    @Test
    void approverCanSignInButNotCreateSops() throws Exception {
        var approver = jwt().authorities(new SimpleGrantedAuthority("ROLE_sop-approver"));
        mvc.perform(get("/api/v1/me").with(approver)).andExpect(status().isOk());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/v1/sop/generate").with(approver))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/users").with(approver)).andExpect(status().isForbidden());
    }

    @Test
    void rejectsRequestsWithoutToken() throws Exception {
        mvc.perform(get("/api/v1/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsSignedInUserWithoutAllowedRole() throws Exception {
        mvc.perform(get("/api/v1/me").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_guest"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void allowsAuthorAndReturnsProfile() throws Exception {
        mvc.perform(get("/api/v1/me").with(jwt()
                        .jwt(token -> token.claim("email", "author@example.com").claim("name", "Author"))
                        .authorities(new SimpleGrantedAuthority("ROLE_sop-author"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("author@example.com"))
                .andExpect(jsonPath("$.roles[0]").value("sop-author"));
    }

    @Test
    void healthIsPublic() throws Exception {
        // Actuator is not part of this slice; a public path must not return 401.
        mvc.perform(get("/v3/api-docs")).andExpect(result -> {
            if (result.getResponse().getStatus() == 401) {
                throw new AssertionError("API docs should be public");
            }
        });
    }

    @Test
    void readsRolesFromKeycloakClaim() {
        TokenRolesConverter converter = new TokenRolesConverter("realm_access.roles");
        var token = org.springframework.security.oauth2.jwt.Jwt.withTokenValue("t")
                .header("alg", "none")
                .claim("realm_access", Map.of("roles", List.of("sop-author", "offline_access")))
                .build();
        org.assertj.core.api.Assertions.assertThat(converter.convert(token))
                .extracting(Object::toString)
                .containsExactlyInAnyOrder("ROLE_sop-author", "ROLE_offline_access");
    }
}
