package com.sopgenerator.library;

/**
 * Where an SOP is in the approval workflow:
 * DRAFT -> SUBMITTED -> APPROVED, or SUBMITTED -> REJECTED -> (edited) -> SUBMITTED.
 */
public enum SopStatus {
    DRAFT,
    SUBMITTED,
    REJECTED,
    APPROVED;

    /** The owner may edit and submit only drafts and rejected SOPs. */
    public boolean editable() {
        return this == DRAFT || this == REJECTED;
    }

    /** The approver sees everything that was ever submitted, never drafts. */
    public boolean visibleToApprover() {
        return this != DRAFT;
    }
}
