package com.sopgenerator.export.docx;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formatting conventions used by the SOP template. */
public final class DocxFormat {

    public static final String FONT = "Calibri Light";
    public static final int BODY_FONT_SIZE = 11;
    public static final String HEADING_COLOR = "C00000";

    private static final DateTimeFormatter TABLE_DATE = DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter COVER_DATE = DateTimeFormatter.ofPattern("dd/MMM/yyyy", Locale.ENGLISH);

    private DocxFormat() {}

    public static String tableDate(LocalDate date) {
        return date == null ? "" : TABLE_DATE.format(date);
    }

    public static String coverDate(LocalDate date) {
        return date == null ? "" : COVER_DATE.format(date);
    }
}
