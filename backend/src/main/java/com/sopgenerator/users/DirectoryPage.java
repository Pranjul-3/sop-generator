package com.sopgenerator.users;

import java.util.List;

/** One page of users from the directory, plus the total number of matches. */
public record DirectoryPage(List<DirectoryUser> users, long total) {}
