package com.sopgenerator.api.dto;

import com.sopgenerator.library.Visibility;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record GenerateSopRequest(
        @Schema(description = "What the SOP is about", example = "Reset a user's MFA methods in Microsoft Entra ID")
        @NotBlank @Size(max = 2000) String context,

        @NotNull @Valid SopMetadataInput metadata,

        @Schema(description = "Optional Microsoft Learn URLs to use. When empty, sources are found by search.")
        @Size(max = 6) List<@Pattern(regexp = "https://learn\\.microsoft\\.com/.*") String> sourceUrls,
        @Schema(description = "PRIVATE (default) or PUBLIC") Visibility visibility) {

    public GenerateSopRequest {
        sourceUrls = sourceUrls == null ? List.of() : List.copyOf(sourceUrls);
        visibility = visibility == null ? Visibility.DEFAULT : visibility;
    }
}
