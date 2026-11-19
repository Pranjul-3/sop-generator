package com.sopgenerator.library;

/**
 * Who besides the owner and the approver can see an APPROVED SOP (drafts, submitted and rejected
 * SOPs are never shown to anyone else). Only the owner can change this.
 * <ul>
 *   <li>PRIVATE: nobody else.</li>
 *   <li>PUBLIC: an author's SOP is shared with all authors and admins; an admin's SOP with admins only.</li>
 * </ul>
 */
public enum Visibility {
    PUBLIC,
    PRIVATE;

    /** New SOPs are private until the owner shares them. */
    public static final Visibility DEFAULT = PRIVATE;
}
