package ro.universitate.erasmus.entity;

/**
 * Academic semester within an academic year.
 */
public enum Semester {
    FIRST("Semestrul 1"),
    SECOND("Semestrul 2");

    private final String label;

    Semester(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
