package com.mylearn.tracker.plan;

import java.util.Arrays;
import java.util.Locale;

/** Fixed subject area of a plan (stored as TEXT in {@code learning_plan.tag}, nullable). */
public enum PlanTag {
    CS, MATH, SCIENCE, FINANCE, BUSINESS, LANGUAGE, HUMANITIES, OTHER;

    /** Bean-validation pattern: empty/blank or one of the values, case-insensitive. */
    public static final String PATTERN = "(?i)\\s*(CS|MATH|SCIENCE|FINANCE|BUSINESS|LANGUAGE|HUMANITIES|OTHER)?\\s*";
    public static final String MESSAGE = "must be one of CS, MATH, SCIENCE, FINANCE, BUSINESS, LANGUAGE, HUMANITIES, OTHER";

    /** Blank/null becomes null; otherwise case-insensitive match or IllegalArgumentException (REST rejects earlier with a 400). */
    public static String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String v = raw.strip().toUpperCase(Locale.ROOT);
        if (lenient(v) == null) {
            throw new IllegalArgumentException("Invalid tag '%s'; allowed: %s".formatted(raw.strip(), Arrays.toString(values())));
        }
        return v;
    }

    /** Like {@link #normalize} but returns null for unknown values (sync/import never fail on it). */
    public static String lenient(String raw) {
        if (raw == null) {
            return null;
        }
        String v = raw.strip().toUpperCase(Locale.ROOT);
        for (PlanTag t : values()) {
            if (t.name().equals(v)) {
                return v;
            }
        }
        return null;
    }
}
