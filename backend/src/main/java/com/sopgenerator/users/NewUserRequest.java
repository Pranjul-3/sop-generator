package com.sopgenerator.users;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sopgenerator.common.InputPatterns;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** A new user. `designation` (e.g. "Quality Manager") is required for the approver and not allowed otherwise. */
public record NewUserRequest(
        @NotBlank @Email @Size(max = 200) String email,
        @NotBlank @Size(max = 100) @Pattern(regexp = InputPatterns.PERSON_NAME) String firstName,
        @NotBlank @Size(max = 100) @Pattern(regexp = InputPatterns.PERSON_NAME) String lastName,
        @NotNull UserRole role,
        @Size(max = 100) @Pattern(regexp = InputPatterns.TEXT) String designation) {

    @AssertTrue(message = "designation is required for the approver and only allowed for the approver")
    @JsonIgnore // a validation rule, not data
    public boolean isDesignationValid() {
        boolean given = designation != null && !designation.isBlank();
        return role != UserRole.APPROVER ? !given : given;
    }
}
