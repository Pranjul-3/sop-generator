package com.sopgenerator.security;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** The signed-in user, taken from the access token. */
public record CurrentUser(String id, String email, String name, List<String> roles) {

    public static final CurrentUser ANONYMOUS = new CurrentUser("anonymous", "", "Anonymous", List.of());

    public static CurrentUser from(Authentication authentication) {
        if (!(authentication instanceof JwtAuthenticationToken token)) {
            return ANONYMOUS;
        }
        var jwt = token.getToken();
        String email = jwt.getClaimAsString("email");
        String name = jwt.getClaimAsString("name");
        List<String> roles = token.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith(TokenRolesConverter.ROLE_PREFIX))
                .map(a -> a.substring(TokenRolesConverter.ROLE_PREFIX.length()))
                .toList();
        return new CurrentUser(jwt.getSubject(), email == null ? "" : email, name == null ? email : name, roles);
    }
}
