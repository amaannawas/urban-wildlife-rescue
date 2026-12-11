package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A rescue team profile with its skills, equipment, status and workload.
 */
public class RescueTeam {

    private final String teamId;
    private final List<String> members;
    private final List<String> animalCategories;
    private final List<String> skills;
    private final List<Equipment> equipment;
    private TeamStatus status;
    private final int maxIncidents;
    private int currentLoad;
    private final String operatingArea;

    public RescueTeam(String teamId, List<String> members,
                      List<String> animalCategories, List<String> skills,
                      List<Equipment> equipment, TeamStatus status,
                      int maxIncidents, String operatingArea) {
        this.teamId = teamId.trim();
        this.members = new ArrayList<>(members);
        this.animalCategories = new ArrayList<>(animalCategories);
        this.skills = new ArrayList<>(skills);
        this.equipment = new ArrayList<>(equipment);
        this.status = status;
        this.maxIncidents = maxIncidents;
        this.currentLoad = 0;
        this.operatingArea = operatingArea.trim();
    }

    public boolean canHandle(String category) {
        return containsIgnoreCase(animalCategories, category);
    }

    public boolean hasSkill(String skill) {
        return containsIgnoreCase(skills, skill);
    }

    public boolean hasEquipment(List<Equipment> required) {
        for (Equipment needed : required) {
            boolean found = false;
            for (Equipment owned : equipment) {
                if (owned.matches(needed)) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }
        return true;
    }

    // False if the team is unavailable or at its maximum load.
    public synchronized boolean hasCapacity() {
        return status != TeamStatus.UNAVAILABLE && currentLoad < maxIncidents;
    }

    // An available team becomes Assigned.
    public synchronized void addIncident() {
        currentLoad++;
        if (status == TeamStatus.AVAILABLE) {
            status = TeamStatus.ASSIGNED;
        }
    }

    // At zero load an assigned team becomes Available again.
    public synchronized void releaseIncident() {
        if (currentLoad > 0) {
            currentLoad--;
        }
        if (currentLoad == 0 && status == TeamStatus.ASSIGNED) {
            status = TeamStatus.AVAILABLE;
        }
    }

    public String getTeamId() {
        return teamId;
    }

    public List<String> getMembers() {
        return Collections.unmodifiableList(members);
    }

    public List<String> getAnimalCategories() {
        return Collections.unmodifiableList(animalCategories);
    }

    public List<String> getSkills() {
        return Collections.unmodifiableList(skills);
    }

    public List<Equipment> getEquipment() {
        return Collections.unmodifiableList(equipment);
    }

    public synchronized TeamStatus getStatus() {
        return status;
    }

    public synchronized void setStatus(TeamStatus status) {
        this.status = status;
    }

    public int getMaxIncidents() {
        return maxIncidents;
    }

    public synchronized int getCurrentLoad() {
        return currentLoad;
    }

    public String getOperatingArea() {
        return operatingArea;
    }

    private static boolean containsIgnoreCase(List<String> values, String target) {
        if (target == null) {
            return false;
        }
        for (String value : values) {
            if (value.trim().equalsIgnoreCase(target.trim())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public synchronized String toString() {
        return String.format("%s | %s | load %d/%d | area: %s | animals: %s | skills: %s | equipment: %s | members: %s",
                teamId, status, currentLoad, maxIncidents, operatingArea,
                String.join(", ", animalCategories), String.join(", ", skills),
                equipment.isEmpty() ? "none" : equipment.toString().replaceAll("[\\[\\]]", ""),
                String.join(", ", members));
    }
}
