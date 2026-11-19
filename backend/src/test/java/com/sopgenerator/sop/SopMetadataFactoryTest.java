package com.sopgenerator.sop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sopgenerator.api.dto.SopMetadataInput;
import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import com.sopgenerator.domain.SopMetadata;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class SopMetadataFactoryTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 7);

    private final SopMetadataFactory factory =
            new SopMetadataFactory(Clock.fixed(Instant.parse("2026-11-07T10:00:00Z"), ZoneOffset.UTC));

    private SopMetadata create(LocalDate ownerDate) {
        return factory.create(new SopMetadataInput("Reset MFA", "12", "Contoso", null, null,
                "Owner Person", "IT Lead", "Writer", "Identity", "MFA", ownerDate), null);
    }

    @Test
    void fillsOwnerAndDefaultsAndLeavesApprovalEmpty() {
        SopMetadata meta = create(LocalDate.of(2026, 11, 9));

        assertThat(meta.owner()).isEqualTo(new SopMetadata.Signatory("Owner Person", "IT Lead", LocalDate.of(2026, 11, 9)));
        assertThat(meta.approver()).isEqualTo(SopMetadata.Signatory.EMPTY);
        assertThat(meta.effectiveDate()).isNull();
        assertThat(meta.classification()).isEqualTo("C0 (Public)");
        assertThat(meta.revisions().get(0).author()).isEqualTo("Writer");
        assertThat(meta.revisions().get(0).date()).isNull();
        assertThat(meta.category()).isEqualTo("Identity");
    }

    @Test
    void ownerDateDefaultsToTodayAndMayNotBePast() {
        assertThat(create(null).owner().date()).isEqualTo(TODAY);
        assertThatThrownBy(() -> create(LocalDate.of(2026, 11, 1)))
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.errorCode()).isEqualTo(ErrorCode.DATE_IN_PAST));
    }

    @Test
    void approvalPrintsApproverAndDates() {
        SopMetadata approved = create(LocalDate.of(2026, 11, 20))
                .approved(new SopMetadata.Signatory("Sara Khan", "Quality Manager", null), LocalDate.of(2026, 11, 12));

        assertThat(approved.approver()).isEqualTo(new SopMetadata.Signatory("Sara Khan", "Quality Manager", LocalDate.of(2026, 11, 12)));
        assertThat(approved.effectiveDate()).isEqualTo(LocalDate.of(2026, 11, 12));
        assertThat(approved.revisions().get(0).date()).isEqualTo(LocalDate.of(2026, 11, 12));
        // An owner date after the approval would break the date order; it moves to the approval date.
        assertThat(approved.owner().date()).isEqualTo(LocalDate.of(2026, 11, 12));
        assertThat(approved.isDatesInOrder()).isTrue();

        SopMetadata cleared = approved.unapproved();
        assertThat(cleared.approver()).isEqualTo(SopMetadata.Signatory.EMPTY);
        assertThat(cleared.effectiveDate()).isNull();
    }
}
