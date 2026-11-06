package com.sopgenerator.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SuggestNameRequest(
        @Schema(description = "The task the SOP covers", example = "Reset a user's MFA methods in Microsoft Entra ID")
        @NotBlank @Size(max = 2000) String context) {}
