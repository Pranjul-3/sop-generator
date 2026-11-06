package com.sopgenerator.users;

import jakarta.validation.constraints.Email;
import com.sopgenerator.common.InputPatterns;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record NewUserRequest(
        @NotBlank @Email @Size(max = 200) String email,
        @NotBlank @Size(max = 100) @Pattern(regexp = InputPatterns.PERSON_NAME) String firstName,
        @NotBlank @Size(max = 100) @Pattern(regexp = InputPatterns.PERSON_NAME) String lastName,
        boolean admin) {}
