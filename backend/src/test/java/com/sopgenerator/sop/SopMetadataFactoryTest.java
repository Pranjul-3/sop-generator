package com.sopgenerator.sop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;

import com.sopgenerator.api.dto.SopMetadataInput;
import com.sopgenerator.domain.SopMetadata;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class SopMetadataFactoryTest {

    private final SopMetadataFactory factory =
            new SopMetadataFactory(Clock.fixed(Instant.parse("2026-11-07T10:00:00Z"), ZoneOffset.UTC));

    @Test
    void fillsOwnerAndApproverDatesAndDefaults() {
        LocalDate owned = LocalDate.of(2026, 11, 7);
        LocalDate approved = LocalDate.of(2026, 11, 10);
        SopMetadata meta = factory.create(new SopMetadataInput("Reset MFA", "12", "Contoso", null, null, null,
                "Owner Person", "IT Lead", "Approver Person", "Head of IT", "Writer", "Identity", "MFA", owned, approved), null);

        assertThat(meta.owner()).isEqualTo(new SopMetadata.Signatory("Owner Person", "IT Lead", owned));
        assertThat(meta.approver()).isEqualTo(new SopMetadata.Signatory("Approver Person", "Head of IT", approved));
        assertThat(meta.classification()).isEqualTo("C0 (Public)");
        assertThat(meta.revisions().get(0).author()).isEqualTo("Writer");
        assertThat(meta.category()).isEqualTo("Identity");
    }

    private SopMetadata create(LocalDate owner, LocalDate approval, LocalDate effective) {
        return factory.create(new SopMetadataInput("Reset MFA", "12", "Contoso", null, effective, null,
                null, null, null, null, null, null, null, owner, approval), null);
    }

    @Test
    void emptyDatesGetDefaults() {
        LocalDate today = LocalDate.of(2026, 11, 7);
        SopMetadata none = create(null, null, null);
        assertThat(none.owner().date()).isEqualTo(today);
        assertThat(none.approver().date()).isNull();
        assertThat(none.effectiveDate()).isNull();   // not approved = not effective

        SopMetadata approvedLater = create(null, LocalDate.of(2026, 11, 20), null);
        assertThat(approvedLater.effectiveDate()).isEqualTo(LocalDate.of(2026, 11, 20));
    }

    @Test
    void rejectsPastDates() {
        assertThatThrownBy(() -> create(LocalDate.of(2026, 11, 1), null, null))
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.errorCode()).isEqualTo(ErrorCode.DATE_IN_PAST));
        assertThatThrownBy(() -> create(null, LocalDate.of(2026, 11, 20), LocalDate.of(2025, 1, 1)))
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.errorCode()).isEqualTo(ErrorCode.DATE_IN_PAST));
    }

    @Test
    void effectiveDateNeedsApprovalDate() {
        assertThatThrownBy(() -> create(null, null, LocalDate.of(2026, 11, 20)))
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.errorCode()).isEqualTo(ErrorCode.EFFECTIVE_NEEDS_APPROVAL));
    }

    @Test
    void rejectsDatesOutOfOrder() {
        LocalDate d10 = LocalDate.of(2026, 11, 10);
        LocalDate d12 = LocalDate.of(2026, 11, 12);
        assertThatThrownBy(() -> create(d12, d10, null))   // owner after approval
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.errorCode()).isEqualTo(ErrorCode.DATE_ORDER));
        assertThatThrownBy(() -> create(null, d12, d10))   // effective before approval
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.errorCode()).isEqualTo(ErrorCode.DATE_ORDER));
        SopMetadata sameDay = create(d10, d10, d10);
        assertThat(sameDay.effectiveDate()).isEqualTo(d10);
    }
}
