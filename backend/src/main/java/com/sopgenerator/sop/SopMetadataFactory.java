package com.sopgenerator.sop;

import com.sopgenerator.domain.Classification;
import com.sopgenerator.api.dto.SopMetadataInput;
import com.sopgenerator.domain.SopMetadata;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;

/** Turns user input into complete metadata, applying defaults for optional fields. */
@Component
public class SopMetadataFactory {

    static final String DEFAULT_ISSUE = "1.0";
    static final String DEFAULT_CLASSIFICATION = Classification.DEFAULT.label();
    static final String INITIAL_REVISION_NOTE = "Initial draft";

    private final Clock clock;

    public SopMetadataFactory() {
        this(Clock.systemDefaultZone());
    }

    SopMetadataFactory(Clock clock) {
        this.clock = clock;
    }

    public SopMetadata create(SopMetadataInput input, String suggestedSopName) {
        SopDates.Resolved dates = SopDates.resolve(input.ownerDate(), input.approverDate(), input.effectiveDate(), LocalDate.now(clock));
        LocalDate effectiveDate = dates.effective();
        String issue = orDefault(input.issue(), DEFAULT_ISSUE);
        return new SopMetadata(
                orDefault(input.sopName(), orDefault(suggestedSopName, "Standard Operating Procedure")),
                input.sopNumber().strip(),
                input.clientName().strip(),
                issue,
                effectiveDate,
                orDefault(input.classification(), DEFAULT_CLASSIFICATION),
                new SopMetadata.Signatory(orDefault(input.ownerName(), ""), orDefault(input.ownerTitle(), ""), dates.owner()),
                new SopMetadata.Signatory(orDefault(input.approverName(), ""), orDefault(input.approverTitle(), ""), dates.approval()),
                List.of(new SopMetadata.Revision(issue, effectiveDate, INITIAL_REVISION_NOTE,
                        orDefault(input.author(), ""))),
                orDefault(input.category(), ""),
                // A subcategory without a category is dropped (validation rejects it earlier anyway).
                orDefault(input.category(), "").isEmpty() ? "" : orDefault(input.subcategory(), ""));
    }

    private static String orDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.strip();
    }
}
