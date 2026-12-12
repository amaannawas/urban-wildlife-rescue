package service;

import exception.InvalidAnimalTypeException;
import exception.InvalidStatusChangeException;
import exception.InvalidTeamException;
import exception.MissingEquipmentException;
import exception.TeamUnavailableException;
import io.FileManager;
import model.Animal;
import model.IncidentStatus;
import model.RescueIncident;
import model.RescueTeam;
import model.TeamStatus;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * Carries out the Rescue Coordinator's actions: searching for teams,
 * assigning a team, registering teams, re-checking pending incidents
 * and generating the rescue report.
 */
public class RescueCoordinator {

    private static final Logger LOGGER = Logger.getLogger(RescueCoordinator.class.getName());
    private static final int THREAD_COUNT = 4;

    private final IncidentManager manager;
    private final TeamMatcher matcher;
    private final FileManager fileManager;
    private final ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);

    public RescueCoordinator(IncidentManager manager, TeamMatcher matcher, FileManager fileManager) {
        this.manager = manager;
        this.matcher = matcher;
        this.fileManager = fileManager;
    }

    // Reported and Pending Assignment incidents, Critical first.
    public List<RescueIncident> getAssignableIncidents() {
        List<RescueIncident> list = new ArrayList<>();
        for (RescueIncident incident : manager.getAllIncidentsByPriority()) {
            if (isWaiting(incident.getStatus())) {
                list.add(incident);
            }
        }
        return list;
    }

    // With no suitable team the incident becomes Pending Assignment.
    public List<RescueTeam> searchTeams(String incidentId)
            throws InvalidStatusChangeException, IOException {
        RescueIncident incident = findWaitingIncident(incidentId);
        List<RescueTeam> suitable = matcher.findSuitableTeams(incident, manager.getAllTeams());

        IncidentStatus previous = incident.getStatus();
        if (suitable.isEmpty() && previous != IncidentStatus.PENDING_ASSIGNMENT) {
            incident.updateStatus(IncidentStatus.PENDING_ASSIGNMENT);
            try {
                manager.saveAll();
            } catch (IOException e) {
                incident.setStatus(previous);
                throw e;
            }
            LOGGER.info("No suitable team for incident " + incident.getIncidentId() + ", now pending assignment");
        }
        return suitable;
    }

    // A failed save undoes the assignment.
    public synchronized void assignTeam(String incidentId, String teamId)
            throws InvalidStatusChangeException, InvalidTeamException, TeamUnavailableException,
            MissingEquipmentException, IOException {
        RescueIncident incident = findWaitingIncident(incidentId);
        RescueTeam team = manager.findTeam(teamId);
        matcher.validateAssignment(incident, team);

        IncidentStatus previous = incident.getStatus();
        incident.assignTeam(team);
        team.addIncident();
        try {
            manager.saveAll();
        } catch (IOException e) {
            team.releaseIncident();
            incident.setAssignedTeam(null);
            incident.setStatus(previous);
            throw e;
        }
        LOGGER.info("Team " + team.getTeamId() + " assigned to incident " + incident.getIncidentId());
    }

    // A failed save removes the new team again.
    public synchronized void registerTeam(RescueTeam team) throws InvalidTeamException, IOException {
        validateTeam(team);
        manager.addTeam(team);
        try {
            manager.saveAll();
        } catch (IOException e) {
            manager.removeTeam(team.getTeamId());
            throw e;
        }
        LOGGER.info("Team " + team.getTeamId() + " registered");
    }

    // One search task per pending incident; returns when every task has finished.
    public Map<String, List<RescueTeam>> recheckPendingIncidents() {
        List<RescueTeam> teams = manager.getAllTeams();
        Map<String, Future<List<RescueTeam>>> tasks = new LinkedHashMap<>();
        for (RescueIncident incident : manager.getAllIncidentsByPriority()) {
            if (incident.getStatus() == IncidentStatus.PENDING_ASSIGNMENT) {
                tasks.put(incident.getIncidentId(), executor.submit(() -> {
                    List<RescueTeam> found = matcher.findSuitableTeams(incident, teams);
                    LOGGER.info("Searched teams for " + incident.getIncidentId() + " on "
                            + Thread.currentThread().getName() + ": " + found.size() + " suitable");
                    return found;
                }));
            }
        }

        Map<String, List<RescueTeam>> results = new LinkedHashMap<>();
        for (Map.Entry<String, Future<List<RescueTeam>>> task : tasks.entrySet()) {
            try {
                results.put(task.getKey(), task.getValue().get());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (ExecutionException e) {
                LOGGER.warning("Team search for incident " + task.getKey() + " failed: " + e.getCause());
            }
        }
        LOGGER.info("Re-checked " + results.size() + " pending incidents");
        return results;
    }

    // Completed incidents go in one list, every other incident in the pending list.
    public String generateReport() throws IOException {
        List<RescueIncident> completed = new ArrayList<>();
        List<RescueIncident> pending = new ArrayList<>();
        for (RescueIncident incident : manager.getAllIncidentsByPriority()) {
            if (incident.getStatus() == IncidentStatus.COMPLETED) {
                completed.add(incident);
            } else {
                pending.add(incident);
            }
        }
        fileManager.writeReport(completed, pending);

        String summary = "Report saved. Completed: " + completed.size() + ". Pending: " + pending.size();
        List<String> counts = new ArrayList<>();
        for (IncidentStatus status : IncidentStatus.values()) {
            int count = 0;
            for (RescueIncident incident : pending) {
                if (incident.getStatus() == status) {
                    count++;
                }
            }
            if (count > 0) {
                counts.add(status + " " + count);
            }
        }
        if (!counts.isEmpty()) {
            summary += " (" + String.join(", ", counts) + ")";
        }
        return summary + ".";
    }

    public void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    private RescueIncident findWaitingIncident(String incidentId) throws InvalidStatusChangeException {
        RescueIncident incident = manager.findIncident(incidentId);
        if (incident == null || !isWaiting(incident.getStatus())) {
            throw new InvalidStatusChangeException("Incident " + incidentId + " is not waiting for a team.");
        }
        return incident;
    }

    // Same rules as a team row in teams.csv.
    private void validateTeam(RescueTeam team) throws InvalidTeamException {
        if (team == null || team.getTeamId().isEmpty()) {
            throw new InvalidTeamException("Team ID is missing.");
        }
        String id = team.getTeamId();
        if (isBlankList(team.getMembers())) {
            throw new InvalidTeamException("Team " + id + " has no members.");
        }
        if (isBlankList(team.getAnimalCategories())) {
            throw new InvalidTeamException("Team " + id + " has no animal categories.");
        }
        if (isBlankList(team.getSkills())) {
            throw new InvalidTeamException("Team " + id + " has no rescue skills.");
        }
        // Each category needs its handling skill, otherwise the team could never be matched.
        for (String category : team.getAnimalCategories()) {
            Animal animal;
            try {
                animal = Animal.createAnimal(category);
            } catch (InvalidAnimalTypeException e) {
                throw new InvalidTeamException("Team " + id + ": " + e.getMessage());
            }
            if (!team.hasSkill(animal.getRequiredSkill())) {
                throw new InvalidTeamException("Team " + id + " handles " + animal.getCategory().toLowerCase()
                        + "s but has no " + animal.getRequiredSkill() + " skill.");
            }
        }
        if (team.getMaxIncidents() < 1) {
            throw new InvalidTeamException("Team " + id + " must handle at least 1 incident at a time.");
        }
        if (team.getStatus() == null || team.getStatus() == TeamStatus.ASSIGNED) {
            throw new InvalidTeamException("A new team must start as Available or Unavailable.");
        }
    }

    private boolean isBlankList(List<String> values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return false;
            }
        }
        return true;
    }

    private boolean isWaiting(IncidentStatus status) {
        return status == IncidentStatus.REPORTED || status == IncidentStatus.PENDING_ASSIGNMENT;
    }
}
