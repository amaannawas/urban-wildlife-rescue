package model;

/**
 * Availability of a rescue team.
 */
public enum TeamStatus {
    AVAILABLE("Available"),
    ASSIGNED("Assigned"),
    UNAVAILABLE("Unavailable");

    private final String label;

    TeamStatus(String label) {
        this.label = label;
    }

    // Readable name for console output; CSV files use name().
    @Override
    public String toString() {
        return label;
    }
}
