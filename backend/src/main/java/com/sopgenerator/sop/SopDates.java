package com.sopgenerator.sop;

import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import java.time.LocalDate;

/**
 * Date rules:
 * <ul>
 *   <li>The owner date of a new SOP may not be in the past; it defaults to today.</li>
 *   <li>The approval date is the day the approver approves; the SOP takes effect that day.</li>
 *   <li>Owner date ≤ approval date ≤ effective date, and no effective date without approval.</li>
 * </ul>
 * "Today" allows one day of slack, so a browser in an earlier time zone than the server is not
 * told its today is in the past.
 */
public final class SopDates {

    private SopDates() {}

    /** The owner date of a new SOP: the given date (not in the past) or today. */
    public static LocalDate ownerDate(LocalDate owner, LocalDate today) {
        if (owner != null && owner.isBefore(today.minusDays(1))) {
            throw new AppException(ErrorCode.DATE_IN_PAST, "Owner date " + owner + " is before " + today);
        }
        return owner != null ? owner : today;
    }

    /** Owner ≤ approval ≤ effective, and no effective date without an approval date; any date may be missing otherwise. */
    public static boolean inOrder(LocalDate owner, LocalDate approval, LocalDate effective) {
        return !(effective != null && approval == null)
                && !(owner != null && approval != null && owner.isAfter(approval))
                && !(approval != null && effective != null && effective.isBefore(approval));
    }
}
