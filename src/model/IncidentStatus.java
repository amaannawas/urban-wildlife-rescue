package model;

/**
 * Stages an incident moves through.
 */
public enum IncidentStatus {
    REPORTED("Reported"),
    PENDING_ASSIGNMENT("Pending assignment"),
    ASSIGNED("Assigned"),
    IN_PROGRESS("In progress"),
    COMPLETED("Completed");

    private final String label;

    IncidentStatus(String label) {
        this.label = label;
    }

    // Readable name for console output; CSV files use name().
    @Override
    public String toString() {
        return label;
    }
}
