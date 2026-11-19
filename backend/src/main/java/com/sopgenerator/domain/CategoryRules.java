package com.sopgenerator.domain;

/** Category and subcategory are optional, but a subcategory only makes sense under a category. */
public final class CategoryRules {

    private CategoryRules() {}

    public static boolean subcategoryAllowed(String category, String subcategory) {
        return isBlank(subcategory) || !isBlank(category);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
