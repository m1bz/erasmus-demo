package ro.universitate.erasmus.entity;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Immutable Value Object representing an academic year in {@code YYYY-YYYY} format.
 */
public final class AcademicYear implements Comparable<AcademicYear> {
    private static final Pattern FORMAT = Pattern.compile("^\\d{4}-\\d{4}$");

    private final String value;

    private AcademicYear(String value) {
        this.value = value;
    }

    /**
     * Parses and validates an academic year string such as {@code 2026-2027}.
     */
    public static AcademicYear of(String raw) {
        if (raw == null || !isValidFormat(raw.trim())) {
            throw new IllegalArgumentException("An academic invalid: " + raw);
        }
        return new AcademicYear(raw.trim());
    }

    /**
     * Creates an instance without throwing on malformed legacy strings; used when reading/validating integrity.
     */
    public static AcademicYear raw(String raw) {
        return raw == null ? null : new AcademicYear(raw);
    }

    public static boolean isValidFormat(String raw) {
        if (raw == null || !FORMAT.matcher(raw).matches()) {
            return false;
        }
        int start = Integer.parseInt(raw.substring(0, 4));
        int end = Integer.parseInt(raw.substring(5, 9));
        return end == start + 1;
    }

    public String value() {
        return value;
    }

    public boolean isBlank() {
        return value == null || value.isBlank();
    }

    @Override
    public int compareTo(AcademicYear other) {
        return String.CASE_INSENSITIVE_ORDER.compare(this.value, other.value);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AcademicYear that)) return false;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
