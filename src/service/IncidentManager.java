package service;

import exception.DuplicateIncidentException;
import exception.InvalidAnimalTypeException;
import exception.InvalidPriorityException;
import exception.InvalidStatusChangeException;
import exception.InvalidTeamException;
import exception.MissingLocationException;
import io.FileManager;
import model.Animal;
import model.Condition;
import model.IncidentStatus;
import model.Reporter;
import model.RescueIncident;
import model.RescueTeam;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

/**
 * Stores incidents and teams and handles reporting, viewing,
 * status updates, loading and saving.
 */
public class IncidentManager {

    private static final Logger LOGGER = Logger.getLogger(IncidentManager.class.getName());
    private static final String ID_PREFIX = "INC-";
    private static final int THREAD_COUNT = 4;

    private final ConcurrentHashMap<String, RescueIncident> incidents = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, RescueTeam> teams = new ConcurrentHashMap<>();
    private final AtomicInteger idCounter = new AtomicInteger(0);
    private final ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
    private final FileManager fileManager;
    private final PriorityCalculator calculator;
    private volatile boolean savingBlocked = false;

    public IncidentManager(FileManager fileManager, PriorityCalculator calculator) {
        this.fileManager = fileManager;
        this.calculator = calculator;
    }

    // If a file cannot be read, saving is blocked so the existing files are not overwritten.
    public void loadData() throws IOException {
        List<RescueIncident> loaded;
        try {
            for (RescueTeam team : fileManager.loadTeams()) {
                teams.put(key(team.getTeamId()), team);
            }
            loaded = fileManager.loadIncidents(teams);
        } catch (IOException e) {
            savingBlocked = true;
            throw e;
        }
        for (RescueIncident incident : loaded) {
            incidents.put(key(incident.getIncidentId()), incident);
        }
        idCounter.set(highestIdNumber());
        assessPrioritiesConcurrently(loaded);
    }

    public String reportIncident(String animalType, Condition condition, String location,
                                 int animalCount, boolean immediateDanger,
                                 String specialRequirements, Reporter reporter)
            throws InvalidAnimalTypeException, MissingLocationException,
            InvalidPriorityException, IOException {
        validateDetails(animalType, location);
        String incidentId = generateIncidentId();
        RescueIncident incident = new RescueIncident(incidentId, animalType, condition, location,
                animalCount, immediateDanger, specialRequirements, reporter);
        assessPriority(incident);

        incidents.put(key(incidentId), incident);
        try {
            checkSavingAllowed();
            fileManager.saveIncidents(incidents.values());
        } catch (IOException e) {
            incidents.remove(key(incidentId));
            throw e;
        }
        LOGGER.info("Incident " + incidentId + " reported with priority " + incident.getPriority());
        return incidentId;
    }

    // One task per incident; returns when every task has finished.
    public void assessPrioritiesConcurrently(List<RescueIncident> list) {
        List<Future<?>> tasks = new ArrayList<>();
        for (RescueIncident incident : list) {
            tasks.add(executor.submit(() -> {
                try {
                    assessPriority(incident);
                    LOGGER.info(incident.getIncidentId() + " assessed as " + incident.getPriority()
                            + " on " + Thread.currentThread().getName());
                } catch (InvalidPriorityException e) {
                    LOGGER.warning("Could not assess incident " + incident.getIncidentId()
                            + ": " + e.getMessage());
                }
            }));
        }
        for (Future<?> task : tasks) {
            try {
                task.get();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (ExecutionException e) {
                LOGGER.warning("Priority task failed: " + e.getCause());
            }
        }
        LOGGER.info("Assessed the priority of " + list.size() + " incidents");
    }

    public RescueIncident findIncident(String incidentId) {
        if (incidentId == null) {
            return null;
        }
        return incidents.get(key(incidentId));
    }

    // Returns null unless the incident exists and was reported by this identifier.
    public RescueIncident viewMyIncident(String incidentId, String identifier) {
        RescueIncident incident = findIncident(incidentId);
        if (incident != null && incident.isOwnedBy(identifier)) {
            return incident;
        }
        return null;
    }

    // Critical first, then highest score, then incident ID.
    public List<RescueIncident> getAllIncidentsByPriority() {
        List<RescueIncident> list = new ArrayList<>(incidents.values());
        list.sort(Comparator.comparing(RescueIncident::getPriority,
                        Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(RescueIncident::getPriorityScore, Comparator.reverseOrder())
                .thenComparing(RescueIncident::getIncidentId));
        return list;
    }

    // Assigned and In Progress incidents of one team.
    public List<RescueIncident> getActiveIncidentsForTeam(String teamId) {
        List<RescueIncident> active = new ArrayList<>();
        for (RescueIncident incident : getAllIncidentsByPriority()) {
            RescueTeam team = incident.getAssignedTeam();
            if (team != null && team.getTeamId().equalsIgnoreCase(teamId.trim())
                    && isActive(incident.getStatus())) {
                active.add(incident);
            }
        }
        return active;
    }

    // Completing an incident lowers the team workload; a failed save undoes the change.
    public synchronized void updateIncidentStatus(String incidentId, String teamId, IncidentStatus newStatus)
            throws InvalidTeamException, InvalidStatusChangeException, IOException {
        RescueTeam team = findTeam(teamId);
        RescueIncident incident = findIncident(incidentId);
        if (incident == null || incident.getAssignedTeam() != team || !isActive(incident.getStatus())) {
            throw new InvalidStatusChangeException("Incident " + incidentId
                    + " is not an active incident of team " + team.getTeamId() + ".");
        }

        IncidentStatus previous = incident.getStatus();
        incident.updateStatus(newStatus);
        boolean released = newStatus == IncidentStatus.COMPLETED;
        if (released) {
            team.releaseIncident();
        }

        try {
            saveAll();
        } catch (IOException e) {
            incident.setStatus(previous);
            if (released) {
                team.addIncident();
            }
            throw e;
        }
        LOGGER.info("Incident " + incident.getIncidentId() + " changed from " + previous + " to " + newStatus);
    }

    public void addTeam(RescueTeam team) throws InvalidTeamException {
        if (teams.putIfAbsent(key(team.getTeamId()), team) != null) {
            throw new InvalidTeamException("Team ID " + team.getTeamId() + " already exists.");
        }
    }

    // Used to undo a team registration that could not be saved.
    public void removeTeam(String teamId) {
        teams.remove(key(teamId));
    }

    public RescueTeam findTeam(String teamId) throws InvalidTeamException {
        RescueTeam team = teamId == null ? null : teams.get(key(teamId));
        if (team == null) {
            throw new InvalidTeamException("No team found with ID " + teamId + ".");
        }
        return team;
    }

    public List<RescueTeam> getAllTeams() {
        List<RescueTeam> list = new ArrayList<>(teams.values());
        list.sort(Comparator.comparing(RescueTeam::getTeamId, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    // Teams are saved first, so a failed incidents write leaves the files consistent.
    public void saveAll() throws IOException {
        checkSavingAllowed();
        fileManager.saveTeams(teams.values());
        fileManager.saveIncidents(incidents.values());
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

    // A clash with a loaded ID is logged and the next number is tried.
    private String generateIncidentId() {
        while (true) {
            String incidentId = String.format("%s%04d", ID_PREFIX, idCounter.incrementAndGet());
            try {
                checkUniqueId(incidentId);
                return incidentId;
            } catch (DuplicateIncidentException e) {
                LOGGER.warning(e.getMessage() + " Generating a new ID.");
            }
        }
    }

    private void validateDetails(String animalType, String location)
            throws InvalidAnimalTypeException, MissingLocationException {
        Animal.createAnimal(animalType);
        if (location == null || location.isBlank()) {
            throw new MissingLocationException("Location is missing. Please enter the approximate location.");
        }
    }

    private void assessPriority(RescueIncident incident) throws InvalidPriorityException {
        int score = calculator.calculateScore(incident);
        incident.setPriority(score, calculator.categorise(score));
    }

    private void checkUniqueId(String incidentId) throws DuplicateIncidentException {
        if (incidents.containsKey(key(incidentId))) {
            throw new DuplicateIncidentException("Incident ID " + incidentId + " already exists.");
        }
    }

    private void checkSavingAllowed() throws IOException {
        if (savingBlocked) {
            throw new IOException("Saving is disabled because the data files could not be loaded at start-up.");
        }
    }

    private int highestIdNumber() {
        int highest = 0;
        for (String id : incidents.keySet()) {
            if (id.matches(ID_PREFIX + "\\d{1,9}")) {
                highest = Math.max(highest, Integer.parseInt(id.substring(ID_PREFIX.length())));
            }
        }
        return highest;
    }

    private boolean isActive(IncidentStatus status) {
        return status == IncidentStatus.ASSIGNED || status == IncidentStatus.IN_PROGRESS;
    }

    private static String key(String id) {
        return id.trim().toUpperCase();
    }
}
