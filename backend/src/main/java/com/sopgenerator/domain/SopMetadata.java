package com.sopgenerator.domain;

import com.sopgenerator.common.InputPatterns;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

/** Cover page, "Document Version" and "Revision History" data. */
public record SopMetadata(
        @NotBlank String sopName,
        @NotBlank @Pattern(regexp = InputPatterns.DIGITS) String sopNumber,
        @NotBlank String clientName,
        @NotBlank @Pattern(regexp = InputPatterns.VERSION) String issue,
        /** Empty until the SOP is approved (see SopDates). */
        LocalDate effectiveDate,
        @NotBlank String classification,
        @Valid Signatory owner,
        @Valid Signatory approver,
        @Valid List<Revision> revisions,
        @Size(max = 100) String category,
        @Size(max = 100) String subcategory) {

    public SopMetadata {
        // Older saved SOPs have no category fields: treat them as empty.
        category = category == null ? "" : category.strip();
        subcategory = subcategory == null ? "" : subcategory.strip();
        owner = owner == null ? Signatory.EMPTY : owner;
        approver = approver == null ? Signatory.EMPTY : approver;
        revisions = revisions == null ? List.of() : List.copyOf(revisions);
    }

    /** Owner date ≤ approval date ≤ effective date (dates may be missing). */
    @AssertTrue(message = "dates out of order")
    @JsonIgnore // a validation rule, not data
    public boolean isDatesInOrder() {
        return com.sopgenerator.sop.SopDates.inOrder(owner == null ? null : owner.date(),
                approver == null ? null : approver.date(), effectiveDate);
    }

    /** A subcategory needs a category. */
    @AssertTrue(message = "subcategory needs a category")
    @JsonIgnore // a validation rule, not data
    public boolean isSubcategoryWithCategory() {
        return CategoryRules.subcategoryAllowed(category, subcategory);
    }

    public record Signatory(@Pattern(regexp = InputPatterns.PERSON_NAME) String name, String title, LocalDate date) {
        public static final Signatory EMPTY = new Signatory("", "", null);
    }

    public record Revision(String version, LocalDate date, String description, String author) {}
}
