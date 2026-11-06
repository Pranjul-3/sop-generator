package com.sopgenerator.domain;

import java.util.List;
import java.util.Objects;

final class Lists {

    private Lists() {}

    /** Returns an immutable copy without nulls, or an empty list for {@code null}. */
    static <T> List<T> safe(List<T> list) {
        return list == null ? List.of() : list.stream().filter(Objects::nonNull).toList();
    }
}
