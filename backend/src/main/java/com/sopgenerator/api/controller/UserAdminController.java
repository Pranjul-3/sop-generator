package com.sopgenerator.api.controller;

import com.sopgenerator.security.CurrentUser;
import com.sopgenerator.users.CreatedUserResponse;
import com.sopgenerator.users.NewUserRequest;
import com.sopgenerator.users.LoginDetailsResponse;
import com.sopgenerator.users.UserAdminService;
import com.sopgenerator.users.UserPage;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users")
@Tag(name = "Users (admin)", description = "Add and remove people who may use the app. Admins only.")
public class UserAdminController {

    /** Keycloak user IDs are UUIDs; anything else is rejected before it reaches a URL. */
    private static final String USER_ID = "[A-Za-z0-9-]{1,64}";

    private final UserAdminService service;

    public UserAdminController(UserAdminService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Search users (paged)", description = "Matches name or email. `page` is zero-based; `size` is at most 500.")
    public UserPage list(
            @RequestParam(defaultValue = "") @Size(max = 100) String search,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "25") @Min(1) @Max(500) int size) {
        return service.findUsers(search, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a user", description = "Returns a temporary password once; the user changes it at first sign-in.")
    public CreatedUserResponse add(@Valid @RequestBody NewUserRequest request, Authentication authentication) {
        return service.addUser(request, CurrentUser.from(authentication).email());
    }

    @GetMapping("/{id}/login-details")
    @Operation(summary = "Sign-in details",
            description = "Username, plus the temporary password while the user has not chosen their own.")
    public LoginDetailsResponse loginDetails(@PathVariable @Pattern(regexp = USER_ID) String id) {
        return service.loginDetails(id);
    }

    @PostMapping("/{id}/reset-password")
    @Operation(summary = "Reset password",
            description = "Sets a new temporary password; the user must change it at the next sign-in.")
    public LoginDetailsResponse resetPassword(@PathVariable @Pattern(regexp = USER_ID) String id, Authentication authentication) {
        CurrentUser me = CurrentUser.from(authentication);
        return service.resetPassword(id, me.id(), me.email());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a user")
    public void delete(@PathVariable @Pattern(regexp = USER_ID) String id, Authentication authentication) {
        CurrentUser me = CurrentUser.from(authentication);
        service.deleteUser(id, me.id(), me.email());
    }
}
