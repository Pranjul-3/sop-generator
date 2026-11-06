package com.sopgenerator.common;

/**
 * Allowed characters for user input. Keep in sync with the frontend rules in
 * frontend/src/shared/lib/inputRules.ts. Each pattern also accepts an empty string, so
 * optional fields can be blank (use @NotBlank to require a value).
 */
public final class InputPatterns {

    /** Digits only, e.g. an SOP number "101". */
    public static final String DIGITS = "^[0-9]*$";

    /** Digits and dots, e.g. an issue "1.0". */
    public static final String VERSION = "^[0-9.]*$";

    /** Letters (any language), spaces, apostrophes, hyphens and dots, e.g. "Anne-Marie O'Neil". */
    public static final String PERSON_NAME = "^[\\p{L} '.-]*$";

    /** Free text without symbols such as @ # $ % < >. */
    public static final String TEXT = "^[^<>@#$%^*_=+{}\\[\\]|\\\\~`\"]*$";

    private InputPatterns() {}
}
