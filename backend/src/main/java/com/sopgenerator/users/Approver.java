package com.sopgenerator.users;

/** The single approver: name and designation are printed on approved SOPs. */
public record Approver(String userId, String email, String fullName, String designation) {}
