package com.sopgenerator.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.sopgenerator.common.InputPatterns;
import jakarta.validation.constraints.NotBlank;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Pattern;
import com.sopgenerator.domain.CategoryRules;
import com.sopgenerator.domain.Classification;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Metadata the user provides. Missing optional values get sensible defaults. */
public record SopMetadataInput(
        @Schema(description = "SOP name", example = "Reset User MFA Methods in Microsoft Entra ID") @NotBlank @Size(max = 200) @Pattern(regexp = InputPatterns.TEXT) String sopName,
        @Schema(example = "101") @NotBlank @Size(max = 10) @Pattern(regexp = InputPatterns.DIGITS) String sopNumber,
        @Schema(example = "Ministry of Example") @NotBlank @Size(max = 200) @Pattern(regexp = InputPatterns.TEXT) String clientName,
        @Schema(example = "1.0") @Size(max = 20) @Pattern(regexp = InputPatterns.VERSION) String issue,
        @Schema(description = "Optional; only together with an approval date (defaults to it)") LocalDate effectiveDate,
        @Schema(description = "One of: C0 (Public), C1 (Internal), C2 (Restricted), C3 (Secret), C4 (Top Secret). Default C0 (Public).",
                example = "C0 (Public)")
        @Pattern(regexp = Classification.PATTERN) String classification,
        @Size(max = 100) @Pattern(regexp = InputPatterns.PERSON_NAME) String ownerName,
        @Size(max = 100) @Pattern(regexp = InputPatterns.TEXT) String ownerTitle,
        @Size(max = 100) @Pattern(regexp = InputPatterns.PERSON_NAME) String approverName,
        @Size(max = 100) @Pattern(regexp = InputPatterns.TEXT) String approverTitle,
        @Size(max = 100) @Pattern(regexp = InputPatterns.PERSON_NAME) String author,
        @Schema(description = "Optional", example = "Identity and Access") @Size(max = 100) @Pattern(regexp = InputPatterns.TEXT) String category,
        @Schema(description = "Optional; only allowed together with a category", example = "Multifactor Authentication")
        @Size(max = 100) @Pattern(regexp = InputPatterns.TEXT) String subcategory,
        @Schema(description = "Optional date for the Document Owner row", example = "2026-11-07") LocalDate ownerDate,
        @Schema(description = "Optional date for the Approved by row", example = "2026-11-07") LocalDate approverDate) {

    /** A subcategory needs a category. */
    @AssertTrue(message = "subcategory needs a category")
    @JsonIgnore // a validation rule, not data
    @Schema(hidden = true)
    public boolean isSubcategoryWithCategory() {
        return CategoryRules.subcategoryAllowed(category, subcategory);
    }
}
