package com.sopgenerator.users;

import com.fasterxml.jackson.databind.JsonNode;
import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import com.sopgenerator.config.HttpClientFactory;
import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** {@link UserDirectory} backed by the Keycloak Admin REST API, using the backend's service account. */
@Component
public class KeycloakUserDirectory implements UserDirectory {

    private static final String SERVICE_ACCOUNT_PREFIX = "service-account-";
    private static final String UPDATE_PASSWORD = "UPDATE_PASSWORD";
    private static final String PASSWORD = "password";
    /** Upper bound when reading role members (admins are few). */
    private static final int ROLE_MEMBERS_MAX = 10_000;
    private static final long TOKEN_SAFETY_SECONDS = 30;

    private final UsersProperties properties;
    private final RestClient restClient;
    private final String adminBase;
    private String cachedToken;
    private Instant tokenExpiresAt = Instant.EPOCH;

    public KeycloakUserDirectory(UsersProperties properties, RestClient.Builder builder) {
        this.properties = properties;
        this.restClient = HttpClientFactory.create(builder, properties.keycloakUrl(), properties.timeout());
        this.adminBase = "/admin/realms/" + properties.realm();
    }

    @Override
    public DirectoryPage searchUsers(String search, int first, int max) {
        String query = search == null ? "" : search.strip();
        JsonNode users = call(() -> restClient.get()
                .uri(uri -> uri.path(adminBase + "/users")
                        .queryParam("search", query)
                        .queryParam("first", first)
                        .queryParam("max", max)
                        .queryParam("briefRepresentation", false)
                        .build())
                .header("Authorization", bearer())
                .retrieve()
                .body(JsonNode.class));
        Long total = call(() -> restClient.get()
                .uri(uri -> uri.path(adminBase + "/users/count").queryParam("search", query).build())
                .header("Authorization", bearer())
                .retrieve()
                .body(Long.class));
        List<DirectoryUser> result = new ArrayList<>();
        for (JsonNode user : users) {
            if (user.path("username").asText().startsWith(SERVICE_ACCOUNT_PREFIX)) {
                continue;
            }
            result.add(toDirectoryUser(user));
        }
        return new DirectoryPage(result, total == null ? result.size() : total);
    }

    @Override
    public Set<String> userIdsWithRole(String role) {
        JsonNode users = call(() -> restClient.get()
                .uri(adminBase + "/roles/" + role + "/users?max=" + ROLE_MEMBERS_MAX)
                .header("Authorization", bearer())
                .retrieve()
                .body(JsonNode.class));
        Set<String> ids = new HashSet<>();
        users.forEach(user -> ids.add(user.path("id").asText()));
        return ids;
    }

    @Override
    public String createUser(String email, String firstName, String lastName, String temporaryPassword) {
        Map<String, Object> body = Map.of(
                "username", email,
                "email", email,
                "firstName", firstName,
                "lastName", lastName,
                "enabled", true,
                "emailVerified", true,
                "requiredActions", List.of(UPDATE_PASSWORD),
                "credentials", List.of(Map.of("type", "password", "value", temporaryPassword, "temporary", true)));
        try {
            URI location = call(() -> restClient.post()
                    .uri(adminBase + "/users")
                    .header("Authorization", bearer())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity()
                    .getHeaders()
                    .getLocation());
            if (location == null) {
                throw new AppException(ErrorCode.USER_DIRECTORY_UNAVAILABLE, "Keycloak returned no user location");
            }
            String path = location.getPath();
            return path.substring(path.lastIndexOf('/') + 1);
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode().value() == HttpStatus.CONFLICT.value()) {
                throw new AppException(ErrorCode.USER_ALREADY_EXISTS, "User exists: " + email, ex);
            }
            throw ex;
        }
    }

    @Override
    public void assignRoles(String userId, List<String> roles) {
        List<JsonNode> representations = roles.stream()
                .map(role -> call(() -> restClient.get()
                        .uri(adminBase + "/roles/" + role)
                        .header("Authorization", bearer())
                        .retrieve()
                        .body(JsonNode.class)))
                .toList();
        call(() -> restClient.post()
                .uri(adminBase + "/users/" + userId + "/role-mappings/realm")
                .header("Authorization", bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .body(representations)
                .retrieve()
                .toBodilessEntity());
    }

    @Override
    public void deleteUser(String userId) {
        try {
            call(() -> restClient.delete()
                    .uri(adminBase + "/users/" + userId)
                    .header("Authorization", bearer())
                    .retrieve()
                    .toBodilessEntity());
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
                throw new AppException(ErrorCode.USER_NOT_FOUND, "No user " + userId, ex);
            }
            throw ex;
        }
    }

    @Override
    public DirectoryUser getUser(String userId) {
        try {
            JsonNode user = call(() -> restClient.get()
                    .uri(adminBase + "/users/" + userId)
                    .header("Authorization", bearer())
                    .retrieve()
                    .body(JsonNode.class));
            return toDirectoryUser(user);
        } catch (HttpClientErrorException ex) {
            throw notFoundOr(ex, userId);
        }
    }

    @Override
    public void setTemporaryPassword(String userId, String temporaryPassword) {
        try {
            call(() -> restClient.put()
                    .uri(adminBase + "/users/" + userId + "/reset-password")
                    .header("Authorization", bearer())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("type", "password", "value", temporaryPassword, "temporary", true))
                    .retrieve()
                    .toBodilessEntity());
        } catch (HttpClientErrorException ex) {
            throw notFoundOr(ex, userId);
        }
    }

    @Override
    public void setPasswordNote(String userId, String note) {
        String credentialId = passwordCredential(userId).path("id").asText("");
        if (credentialId.isEmpty()) {
            return;
        }
        call(() -> restClient.put()
                .uri(adminBase + "/users/" + userId + "/credentials/" + credentialId + "/userLabel")
                .header("Authorization", bearer())
                .contentType(MediaType.TEXT_PLAIN)
                .body(note)
                .retrieve()
                .toBodilessEntity());
    }

    @Override
    public Optional<String> passwordNote(String userId) {
        String label = passwordCredential(userId).path("userLabel").asText("");
        return label.isEmpty() ? Optional.empty() : Optional.of(label);
    }

    /** The user's password credential, or a missing node when there is none. */
    private JsonNode passwordCredential(String userId) {
        try {
            JsonNode credentials = call(() -> restClient.get()
                    .uri(adminBase + "/users/" + userId + "/credentials")
                    .header("Authorization", bearer())
                    .retrieve()
                    .body(JsonNode.class));
            for (JsonNode credential : credentials) {
                if (PASSWORD.equals(credential.path("type").asText())) {
                    return credential;
                }
            }
            return com.fasterxml.jackson.databind.node.MissingNode.getInstance();
        } catch (HttpClientErrorException ex) {
            throw notFoundOr(ex, userId);
        }
    }

    private static RuntimeException notFoundOr(HttpClientErrorException ex, String userId) {
        if (ex.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
            return new AppException(ErrorCode.USER_NOT_FOUND, "No user " + userId, ex);
        }
        return ex;
    }

    private static DirectoryUser toDirectoryUser(JsonNode user) {
        boolean mustChange = false;
        for (JsonNode action : user.path("requiredActions")) {
            mustChange |= UPDATE_PASSWORD.equals(action.asText());
        }
        String email = user.path("email").asText(user.path("username").asText());
        return new DirectoryUser(user.path("id").asText(), email,
                user.path("firstName").asText(""), user.path("lastName").asText(""), mustChange,
                Instant.ofEpochMilli(user.path("createdTimestamp").asLong(0)));
    }

    /** Service-account token (client credentials), reused until shortly before it expires. */
    private synchronized String bearer() {
        if (cachedToken == null || Instant.now().isAfter(tokenExpiresAt)) {
            if (properties.clientSecret() == null || properties.clientSecret().isBlank()) {
                throw new AppException(ErrorCode.USER_DIRECTORY_UNAVAILABLE, "KEYCLOAK_ADMIN_CLIENT_SECRET is not set");
            }
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("grant_type", "client_credentials");
            form.add("client_id", properties.clientId());
            form.add("client_secret", properties.clientSecret());
            JsonNode token = call(() -> restClient.post()
                    .uri("/realms/" + properties.realm() + "/protocol/openid-connect/token")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(JsonNode.class));
            cachedToken = token.path("access_token").asText();
            tokenExpiresAt = Instant.now().plusSeconds(token.path("expires_in").asLong(60) - TOKEN_SAFETY_SECONDS);
        }
        return "Bearer " + cachedToken;
    }

    private static <T> T call(java.util.function.Supplier<T> request) {
        try {
            return request.get();
        } catch (HttpClientErrorException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new AppException(ErrorCode.USER_DIRECTORY_UNAVAILABLE, "Keycloak call failed: " + ex.getMessage(), ex);
        }
    }
}
