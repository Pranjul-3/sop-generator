package com.sopgenerator.library;

import java.util.List;

/** One page of saved SOPs; `page` is zero-based. */
public record SavedSopPage(List<SavedSopSummary> items, long total, int page, int size) {}
