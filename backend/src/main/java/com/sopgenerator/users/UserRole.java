package com.sopgenerator.users;

/**
 * What a user may do. AUTHOR creates SOPs, ADMIN also manages users, APPROVER only reviews and
 * approves submitted SOPs (there is at most one approver).
 */
public enum UserRole {
    AUTHOR,
    ADMIN,
    APPROVER
}
