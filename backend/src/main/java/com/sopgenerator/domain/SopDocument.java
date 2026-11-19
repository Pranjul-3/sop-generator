package com.sopgenerator.domain;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** A complete SOP: the user-supplied metadata plus the generated section content. */
public record SopDocument(@NotNull @Valid SopMetadata metadata, @NotNull @Valid SopContent content) {

    public SopDocument withMetadata(SopMetadata newMetadata) {
        return new SopDocument(newMetadata, content);
    }
}
