package com.sopgenerator.api.controller;

import com.sopgenerator.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
@Tag(name = "User", description = "The signed-in user")
public class UserController {

    @GetMapping
    @Operation(summary = "Who am I", description = "Returns the signed-in user's email, name and roles.")
    public CurrentUser me(Authentication authentication) {
        return CurrentUser.from(authentication);
    }
}
