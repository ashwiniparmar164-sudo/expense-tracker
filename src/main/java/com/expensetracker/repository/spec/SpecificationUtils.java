package com.expensetracker.repository.spec;

final class SpecificationUtils {

    static final char LIKE_ESCAPE = '\\';

    private SpecificationUtils() {
    }

    /** Escapes LIKE wildcards so a search for "50%" matches the text "50%" literally. */
    static String escapeLike(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
