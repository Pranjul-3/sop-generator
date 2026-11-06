package com.sopgenerator.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.sopgenerator.common.InputPatterns;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Metadata the user provides. Missing optional values get sensible defaults. */
public record SopMetadataInput(
        @Schema(description = "SOP name", example = "Reset User MFA Methods in Microsoft Entra ID") @NotBlank @Size(max = 200) @Pattern(regexp = InputPatterns.TEXT) String sopName,
        @Schema(example = "101") @NotBlank @Size(max = 10) @Pattern(regexp = InputPatterns.DIGITS) String sopNumber,
        @Schema(example = "Ministry of Example") @NotBlank @Size(max = 200) @Pattern(regexp = InputPatterns.TEXT) String clientName,
        @Schema(example = "1.0") @Size(max = 20) @Pattern(regexp = InputPatterns.VERSION) String issue,
        LocalDate effectiveDate,
        @Size(max = 100) @Pattern(regexp = InputPatterns.TEXT) String classification,
        @Size(max = 100) @Pattern(regexp = InputPatterns.PERSON_NAME) String ownerName,
        @Size(max = 100) @Pattern(regexp = InputPatterns.TEXT) String ownerTitle,
        @Size(max = 100) @Pattern(regexp = InputPatterns.PERSON_NAME) String approverName,
        @Size(max = 100) @Pattern(regexp = InputPatterns.TEXT) String approverTitle,
        @Size(max = 100) @Pattern(regexp = InputPatterns.PERSON_NAME) String author) {}
