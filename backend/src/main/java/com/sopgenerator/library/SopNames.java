package com.sopgenerator.library;

import java.util.Locale;

/** SOP names are unique per owner, ignoring case, outer spaces and repeated inner spaces. */
public final class SopNames {

    private SopNames() {}

    public static String key(String name) {
        return name == null ? "" : name.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
