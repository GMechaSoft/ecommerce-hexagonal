package com.ecommerce.domain.shared;

import org.jspecify.annotations.Nullable;

/**
 * Runtime checks for required values. NullAway proves nullness at compile time, but values
 * that arrive from outside (JSON, the database) are only checked here (ADR 0006).
 */
public final class Preconditions {

    private Preconditions() {
    }

    /** Returns the value, or throws {@link DomainValidationException} naming the field. */
    public static <T> T requireValue(@Nullable T value, String field) {
        if (value == null) {
            throw new DomainValidationException(field + " is required");
        }
        return value;
    }

    /** Returns the text stripped of surrounding blanks; blank text counts as missing. */
    public static String requireText(@Nullable String value, String field) {
        if (value == null || value.isBlank()) {
            throw new DomainValidationException(field + " is required");
        }
        return value.strip();
    }

    /** Like {@link #requireText}, and also checks the maximum length after stripping. */
    public static String requireText(@Nullable String value, String field, int maxLength) {
        var text = requireText(value, field);
        if (text.length() > maxLength) {
            throw new DomainValidationException(field + " must be at most " + maxLength + " characters");
        }
        return text;
    }
}
