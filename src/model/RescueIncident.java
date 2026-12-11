package model;

import exception.InvalidAnimalTypeException;
import exception.InvalidStatusChangeException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One reported rescue incident and its priority, status and assigned team.
 */
public class RescueIncident {

    private final String incidentId;
    private final Animal animal;
    private final Condition condition;
    private final String location;
    private final int animalCount;
    private final boolean immediateDanger;
    private final String specialRequirements;
    private final List<Equipment> requiredEquipment;
    private final Reporter reporter;
    private int priorityScore;
    private Priority priority;
    private IncidentStatus status;
    private RescueTeam assignedTeam;

    // Required equipment is read from the special requirements, separated by commas.
    public RescueIncident(String incidentId, String animalType,
                          Condition condition, String location, int animalCount,
                          boolean immediateDanger, String specialRequirements,
                          Reporter reporter) throws InvalidAnimalTypeException {
        this.incidentId = incidentId;
        this.animal = Animal.createAnimal(animalType);
        this.condition = condition;
        this.location = location.trim();
        this.animalCount = animalCount;
        this.immediateDanger = immediateDanger;
        this.specialRequirements = specialRequirements == null ? "" : specialRequirements.trim();
        this.requiredEquipment = parseEquipment(this.specialRequirements);
        this.reporter = reporter;
        this.status = IncidentStatus.REPORTED;
    }

    public synchronized void setPriority(int score, Priority priority) {
        this.priorityScore = score;
        this.priority = priority;
    }

    // Sets the assigned team and changes the status to Assigned.
    public synchronized void assignTeam(RescueTeam team) {
        this.assignedTeam = team;
        this.status = IncidentStatus.ASSIGNED;
    }

    // Allowed: Reported/Pending to Pending, Assigned to In Progress, In Progress to Completed.
    public synchronized void updateStatus(IncidentStatus newStatus) throws InvalidStatusChangeException {
        boolean allowed;
        switch (newStatus) {
            case PENDING_ASSIGNMENT:
                allowed = status == IncidentStatus.REPORTED || status == IncidentStatus.PENDING_ASSIGNMENT;
                break;
            case IN_PROGRESS:
                allowed = status == IncidentStatus.ASSIGNED;
                break;
            case COMPLETED:
                allowed = status == IncidentStatus.IN_PROGRESS;
                break;
            default:
                allowed = false;
        }
        if (!allowed) {
            throw new InvalidStatusChangeException(
                    "Cannot change incident " + incidentId + " from " + status + " to " + newStatus + ".");
        }
        this.status = newStatus;
    }

    public boolean isOwnedBy(String identifier) {
        return identifier != null && reporter.getIdentifier().equalsIgnoreCase(identifier.trim());
    }

    public List<Equipment> getRequiredEquipment() {
        return Collections.unmodifiableList(requiredEquipment);
    }

    public String getIncidentId() {
        return incidentId;
    }

    public Animal getAnimal() {
        return animal;
    }

    public Condition getCondition() {
        return condition;
    }

    public String getLocation() {
        return location;
    }

    public int getAnimalCount() {
        return animalCount;
    }

    public boolean isImmediateDanger() {
        return immediateDanger;
    }

    public String getSpecialRequirements() {
        return specialRequirements;
    }

    public Reporter getReporter() {
        return reporter;
    }

    public synchronized int getPriorityScore() {
        return priorityScore;
    }

    public synchronized Priority getPriority() {
        return priority;
    }

    public synchronized IncidentStatus getStatus() {
        return status;
    }

    // Skips the order check; used when loading from CSV or undoing a change.
    public synchronized void setStatus(IncidentStatus status) {
        this.status = status;
    }

    public synchronized RescueTeam getAssignedTeam() {
        return assignedTeam;
    }

    // Used when loading from CSV or undoing an assignment.
    public synchronized void setAssignedTeam(RescueTeam team) {
        this.assignedTeam = team;
    }

    private static List<Equipment> parseEquipment(String text) {
        List<Equipment> list = new ArrayList<>();
        for (String part : text.split(",")) {
            if (!part.isBlank()) {
                list.add(new Equipment(part));
            }
        }
        return list;
    }

    @Override
    public synchronized String toString() {
        return String.format("%s | %s | %s %s x%d | location: %s | danger: %s | needs: %s | status: %s | team: %s",
                incidentId,
                priority == null ? "not assessed" : priority + " (" + priorityScore + ")",
                condition, animal.getCategory(), animalCount, location,
                immediateDanger ? "yes" : "no",
                specialRequirements.isEmpty() ? "none" : specialRequirements,
                status,
                assignedTeam == null ? "none" : assignedTeam.getTeamId());
    }
}
