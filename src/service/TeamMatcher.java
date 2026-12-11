package service;

import exception.InvalidTeamException;
import exception.MissingEquipmentException;
import exception.TeamUnavailableException;
import model.Animal;
import model.Equipment;
import model.RescueIncident;
import model.RescueTeam;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Finds and ranks the rescue teams that are suitable for an incident,
 * and checks a chosen team before it is assigned.
 */
public class TeamMatcher {

    // Ranked by location match, then fewest current incidents, then team ID.
    public List<RescueTeam> findSuitableTeams(RescueIncident incident, List<RescueTeam> teams) {
        List<RescueTeam> suitable = new ArrayList<>();
        for (RescueTeam team : teams) {
            if (isSuitable(incident, team)) {
                suitable.add(team);
            }
        }
        suitable.sort(Comparator
                .comparingInt((RescueTeam team) -> locationScore(incident, team)).reversed()
                .thenComparingInt(RescueTeam::getCurrentLoad)
                .thenComparing(RescueTeam::getTeamId, String.CASE_INSENSITIVE_ORDER));
        return suitable;
    }

    public void validateAssignment(RescueIncident incident, RescueTeam team)
            throws InvalidTeamException, TeamUnavailableException, MissingEquipmentException {
        Animal animal = incident.getAnimal();
        if (!team.canHandle(animal.getCategory()) || !team.hasSkill(animal.getRequiredSkill())) {
            throw new InvalidTeamException("Team " + team.getTeamId() + " cannot handle "
                    + animal.getCategory().toLowerCase() + " rescues.");
        }
        if (!team.hasCapacity()) {
            throw new TeamUnavailableException("Team " + team.getTeamId()
                    + " is unavailable or already at its maximum number of incidents.");
        }
        List<Equipment> required = incident.getRequiredEquipment();
        if (!team.hasEquipment(required)) {
            throw new MissingEquipmentException("Team " + team.getTeamId()
                    + " does not have all the required equipment: " + required + ".");
        }
    }

    private boolean isSuitable(RescueIncident incident, RescueTeam team) {
        Animal animal = incident.getAnimal();
        return team.canHandle(animal.getCategory())
                && team.hasSkill(animal.getRequiredSkill())
                && team.hasEquipment(incident.getRequiredEquipment())
                && team.hasCapacity();
    }

    // 1 if the incident location mentions the team's operating area, otherwise 0.
    private int locationScore(RescueIncident incident, RescueTeam team) {
        String location = incident.getLocation().toLowerCase();
        String area = team.getOperatingArea().toLowerCase();
        return !area.isEmpty() && location.contains(area) ? 1 : 0;
    }
}
