package com.sopgenerator.users;

import java.util.List;

/** One page of users for the Users page. `page` is zero-based. `approverExists` disables adding a second approver. */
public record UserPage(List<ManagedUser> items, long total, int page, int size, boolean approverExists) {}
