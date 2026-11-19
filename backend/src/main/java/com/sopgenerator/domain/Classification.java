package com.sopgenerator.domain;

import java.util.Arrays;
import java.util.List;

/**
 * Document classification levels (company standard). The label is what appears in the SOP
 * (Document Classification row and footer) and what the API accepts.
 */
public enum Classification {
    C0("C0 (Public)"),
    C1("C1 (Internal)"),
    C2("C2 (Restricted)"),
    C3("C3 (Secret)"),
    C4("C4 (Top Secret)");

    /** Used when none is chosen. */
    public static final Classification DEFAULT = C0;

    /** Regex matching exactly one of the labels (for request validation). */
    public static final String PATTERN = "^(C0 \\(Public\\)|C1 \\(Internal\\)|C2 \\(Restricted\\)|C3 \\(Secret\\)|C4 \\(Top Secret\\))$";

    private final String label;

    Classification(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static List<String> labels() {
        return Arrays.stream(values()).map(Classification::label).toList();
    }
}
