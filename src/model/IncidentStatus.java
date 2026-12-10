package model;

/**
 * Stages an incident moves through.
 */
public enum IncidentStatus {
    REPORTED,
    PENDING_ASSIGNMENT,
    ASSIGNED,
    IN_PROGRESS,
    COMPLETED
}
