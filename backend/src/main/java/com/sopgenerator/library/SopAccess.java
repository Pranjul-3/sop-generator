package com.sopgenerator.library;

import com.sopgenerator.security.CurrentUser;
import com.sopgenerator.security.SecurityProperties;
import org.springframework.stereotype.Component;

/**
 * Who may see and do what with an SOP. The list queries in SavedSopRepository follow the same rules.
 * <ul>
 *   <li>Owner: always sees it; edits drafts and rejected SOPs and submits them (a rejected one only after
 *       changing it); clones approved and rejected
 *       SOPs; deletes and shares any time.</li>
 *   <li>Approver: sees every SOP that was submitted (public or private); approves or rejects submitted ones.</li>
 *   <li>Everyone else: approved SOPs only, following {@link Visibility}.</li>
 *   <li>Download: approved SOPs only, for anyone who can see them.</li>
 *   <li>Comments: seen by the owner and the approver only. The approver starts threads on submitted
 *       SOPs; both reply while the SOP is submitted or rejected.</li>
 * </ul>
 */
@Component
public class SopAccess {

    private final SecurityProperties security;

    public SopAccess(SecurityProperties security) {
        this.security = security;
    }

    public boolean canView(SavedSopEntity sop, CurrentUser user) {
        if (isOwner(sop, user)) {
            return true;
        }
        if (isApprover(user)) {
            return sop.getStatus().visibleToApprover();
        }
        return sop.getStatus() == SopStatus.APPROVED && sop.getVisibility() == Visibility.PUBLIC
                && (!sop.isOwnerAdmin() || isAdmin(user));
    }

    public Permissions permissions(SavedSopEntity sop, CurrentUser user) {
        boolean owner = isOwner(sop, user);
        boolean approver = isApprover(user);
        boolean editable = owner && sop.getStatus().editable();
        boolean submitted = sop.getStatus() == SopStatus.SUBMITTED;
        boolean underReview = submitted || sop.getStatus() == SopStatus.REJECTED;
        boolean changedIfRejected = sop.getStatus() != SopStatus.REJECTED || sop.isChangedSinceReview();
        return new Permissions(
                editable,
                editable && changedIfRejected,
                approver && submitted,
                sop.getStatus() == SopStatus.APPROVED,
                owner && (sop.getStatus() == SopStatus.APPROVED || sop.getStatus() == SopStatus.REJECTED),
                owner,
                canSeeComments(sop, user),
                approver && submitted,
                (owner || approver) && underReview);
    }

    /** Review comments are between the owner and the approver. */
    public boolean canSeeComments(SavedSopEntity sop, CurrentUser user) {
        return isOwner(sop, user) || (isApprover(user) && sop.getStatus().visibleToApprover());
    }

    public boolean isOwner(SavedSopEntity sop, CurrentUser user) {
        return sop.getOwnerId().equals(user.id());
    }

    public boolean isApprover(CurrentUser user) {
        return user.roles().contains(security.approverRole());
    }

    public boolean isAdmin(CurrentUser user) {
        return user.roles().contains(security.adminRole());
    }

    /** What the current user may do with one SOP; the web app shows buttons from this. */
    public record Permissions(
            boolean edit, boolean submit, boolean review, boolean download, boolean cloneSop, boolean manage,
            boolean seeComments, boolean startThread, boolean reply) {}
}
