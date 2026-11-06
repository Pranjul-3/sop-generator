package com.sopgenerator.export.docx;

/** Body section headings, in template order. Word numbers them automatically. */
public enum SopSection {
    PURPOSE("Purpose"),
    SCOPE("Scope"),
    DEFINITIONS("Definitions"),
    RESPONSIBILITIES("Responsibilities"),
    HEALTH_SAFETY("Health & Safety Warnings / Cautions"),
    EQUIPMENT("Equipment & Supplies"),
    TRAINING("Training / Qualification / Certifications"),
    ACCESS("Access & Clearances / Approvals"),
    TIMEFRAME("Timeframe & Frequency"),
    PROCEDURE("Specific Procedure"),
    QUALITY("Quality Control and Quality Assurance"),
    DEVIATIONS("Deviations Reporting"),
    METRICS("Metrics"),
    FORMS("Forms / Templates to be used"),
    INTERNAL_EXTERNAL_REFERENCES("Internal and External Reference"),
    REFERENCES("References");

    private final String title;

    SopSection(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }
}
