package com.sopgenerator.library;

/**
 * Who besides the owner can see an SOP (only the owner can edit, delete or change this):
 * <ul>
 *   <li>Author's SOP: PRIVATE = admins; PUBLIC = all authors and admins.</li>
 *   <li>Admin's SOP: PRIVATE = nobody else; PUBLIC = all admins (not authors).</li>
 * </ul>
 */
public enum Visibility {
    PUBLIC,
    PRIVATE;

    /** New SOPs are private until the owner shares them. */
    public static final Visibility DEFAULT = PRIVATE;
}
