package com.sopgenerator.domain;

import com.sopgenerator.common.InputPatterns;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import java.util.List;

/** Cover page, "Document Version" and "Revision History" data. */
public record SopMetadata(
        @NotBlank String sopName,
        @NotBlank @Pattern(regexp = InputPatterns.DIGITS) String sopNumber,
        @NotBlank String clientName,
        @NotBlank @Pattern(regexp = InputPatterns.VERSION) String issue,
        @NotNull LocalDate effectiveDate,
        @NotBlank String classification,
        @Valid Signatory owner,
        @Valid Signatory approver,
        @Valid List<Revision> revisions) {

    public SopMetadata {
        owner = owner == null ? Signatory.EMPTY : owner;
        approver = approver == null ? Signatory.EMPTY : approver;
        revisions = revisions == null ? List.of() : List.copyOf(revisions);
    }

    public record Signatory(@Pattern(regexp = InputPatterns.PERSON_NAME) String name, String title, LocalDate date) {
        public static final Signatory EMPTY = new Signatory("", "", null);
    }

    public record Revision(String version, LocalDate date, String description, String author) {}
}
