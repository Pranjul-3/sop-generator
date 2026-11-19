package com.sopgenerator.library;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Request bodies for review comments. Comment length limits come from ReviewProperties. */
public final class CommentRequests {

    /** A section key, optionally followed by up to two item indexes, e.g. "purpose", "definitions:3", "procedure:0:2". */
    public static final String ANCHOR = "^[a-zA-Z]{1,40}(:[0-9]{1,4}){0,2}$";

    private CommentRequests() {}

    public record NewThread(
            @NotBlank @Pattern(regexp = ANCHOR) String anchor,
            @Size(max = 2000) String quote,
            String body) {}

    public record Reply(String body) {}

    public record Resolve(boolean resolved) {}
}
