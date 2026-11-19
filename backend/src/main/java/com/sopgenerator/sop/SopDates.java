package com.sopgenerator.sop;

import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import java.time.LocalDate;

/**
 * Date rules for a new SOP:
 * <ul>
 *   <li>No date may be in the past.</li>
 *   <li>Owner date ≤ approval date ≤ effective date (when the dates are set).</li>
 *   <li>An SOP cannot take effect before it is approved: no effective date without an approval date.</li>
 *   <li>Defaults: owner date = today; effective date = the approval date (none without one).
 *       The approval date has no default.</li>
 * </ul>
 * "Today" allows one day of slack, so a browser in an earlier time zone than the server is not
 * told its today is in the past.
 */
public final class SopDates {

    private SopDates() {}

    /** The three dates after defaults. */
    public record Resolved(LocalDate owner, LocalDate approval, LocalDate effective) {}

    public static Resolved resolve(LocalDate owner, LocalDate approval, LocalDate effective, LocalDate today) {
        LocalDate earliest = today.minusDays(1);
        for (LocalDate date : new LocalDate[] {owner, approval, effective}) {
            if (date != null && date.isBefore(earliest)) {
                throw new AppException(ErrorCode.DATE_IN_PAST, "Date " + date + " is before " + today);
            }
        }
        if (effective != null && approval == null) {
            throw new AppException(ErrorCode.EFFECTIVE_NEEDS_APPROVAL, "Effective date " + effective + " without an approval date");
        }
        LocalDate ownerDate = owner != null ? owner : today;
        LocalDate effectiveDate = effective != null ? effective : approval;
        checkOrder(ownerDate, approval, effectiveDate);
        return new Resolved(ownerDate, approval, effectiveDate);
    }

    /**
     * Owner ≤ approval ≤ effective, and no effective date without an approval date; any date may
     * be missing otherwise. Used for new and edited SOPs.
     */
    public static boolean inOrder(LocalDate owner, LocalDate approval, LocalDate effective) {
        return !(effective != null && approval == null)
                && !(owner != null && approval != null && owner.isAfter(approval))
                && !(approval != null && effective != null && effective.isBefore(approval));
    }

    private static void checkOrder(LocalDate owner, LocalDate approval, LocalDate effective) {
        if (!inOrder(owner, approval, effective)) {
            throw new AppException(ErrorCode.DATE_ORDER,
                    "Dates out of order: owner " + owner + ", approval " + approval + ", effective " + effective);
        }
    }
}
