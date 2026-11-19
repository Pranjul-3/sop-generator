package com.sopgenerator.api.error;

import java.util.Map;

/** How request fields and parameters are named in error messages shown to users. */
final class FieldLabels {

    private static final Map<String, String> LABELS = Map.ofEntries(
            Map.entry("name", "SOP name"),
            Map.entry("sopName", "SOP name"),
            Map.entry("sopNumber", "SOP number"),
            Map.entry("clientName", "Client name"),
            Map.entry("issue", "Issue"),
            Map.entry("classification", "Classification"),
            Map.entry("category", "Category"),
            Map.entry("subcategory", "Subcategory"),
            Map.entry("ownerName", "Owner name"),
            Map.entry("ownerTitle", "Owner title"),
            Map.entry("ownerDate", "Owner date"),
            Map.entry("author", "Author"),
            Map.entry("context", "Task"),
            Map.entry("sourceUrls", "Source links"),
            Map.entry("search", "Search"),
            Map.entry("page", "Page"),
            Map.entry("size", "Page size"),
            Map.entry("email", "Email"),
            Map.entry("firstName", "First name"),
            Map.entry("lastName", "Last name"),
            Map.entry("role", "Role"),
            Map.entry("designation", "Designation"),
            Map.entry("anchor", "Comment line"),
            Map.entry("quote", "Quoted line"),
            Map.entry("body", "Comment"),
            Map.entry("version", "Version"),
            Map.entry("visibility", "Visibility"),
            Map.entry("id", "ID"),
            Map.entry("exceptId", "SOP"),
            Map.entry("format", "File format"));

    private FieldLabels() {}

    /** "metadata.sopName" -> "SOP name"; unknown fields keep their own name. */
    static String of(String field) {
        String key = field == null ? "" : field.substring(field.lastIndexOf('.') + 1).replaceAll("\\[\\d+]$", "");
        return LABELS.getOrDefault(key, key.isEmpty() ? "A value" : key);
    }
}
