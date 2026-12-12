package io;

import exception.DuplicateIncidentException;
import exception.InvalidAnimalTypeException;
import exception.InvalidCsvDataException;
import model.Animal;
import model.Condition;
import model.Equipment;
import model.IncidentStatus;
import model.Priority;
import model.PublicReporter;
import model.Reporter;
import model.RescueIncident;
import model.RescueTeam;
import model.StaffReporter;
import model.TeamStatus;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Reads and writes the incidents and teams CSV files and writes the rescue report.
 */
public class FileManager {

    private static final Logger LOGGER = Logger.getLogger(FileManager.class.getName());

    private static final String INCIDENTS_HEADER = "incidentId,animalType,condition,location,animalCount,"
            + "immediateDanger,specialRequirements,reporterType,reporterContact,priority,status,assignedTeamId";
    private static final String TEAMS_HEADER =
            "teamId,members,animalCategories,skills,equipment,status,maxIncidents,operatingArea";
    private static final int INCIDENT_COLUMNS = 12;
    private static final int TEAM_COLUMNS = 8;
    private static final String LIST_SEPARATOR = ";";

    private final String incidentsFile;
    private final String teamsFile;
    private final String reportFile;

    public FileManager(String incidentsFile, String teamsFile, String reportFile) {
        this.incidentsFile = incidentsFile;
        this.teamsFile = teamsFile;
        this.reportFile = reportFile;
    }

    // Invalid rows are logged and skipped; only a file that cannot be read is thrown.
    public List<RescueTeam> loadTeams() throws IOException {
        List<String> lines = readDataLines(teamsFile);
        List<RescueTeam> teams = new ArrayList<>();
        Set<String> teamIds = new HashSet<>();

        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }
            try {
                RescueTeam team = parseTeam(lines.get(i));
                if (!teamIds.add(team.getTeamId().toLowerCase())) {
                    throw new InvalidCsvDataException("Duplicate team ID " + team.getTeamId() + ".");
                }
                teams.add(team);
            } catch (InvalidCsvDataException e) {
                logSkippedRow(teamsFile, i + 2, e);
            }
        }
        LOGGER.info("Loaded " + teams.size() + " teams from " + teamsFile);
        return teams;
    }

    // Links each incident to its team and rebuilds the team workloads.
    public List<RescueIncident> loadIncidents(Map<String, RescueTeam> teams) throws IOException {
        List<String> lines = readDataLines(incidentsFile);
        List<RescueIncident> incidents = new ArrayList<>();
        Set<String> incidentIds = new HashSet<>();

        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }
            try {
                RescueIncident incident = parseIncident(lines.get(i), teams);
                if (incidentIds.contains(incident.getIncidentId().toLowerCase())) {
                    throw new DuplicateIncidentException(
                            "Duplicate incident ID " + incident.getIncidentId() + ".");
                }
                if (isActive(incident.getStatus())) {
                    RescueTeam team = incident.getAssignedTeam();
                    if (team.getCurrentLoad() >= team.getMaxIncidents()) {
                        throw new InvalidCsvDataException("Team " + team.getTeamId()
                                + " already has its maximum number of incidents.");
                    }
                    team.addIncident();
                }
                incidentIds.add(incident.getIncidentId().toLowerCase());
                incidents.add(incident);
            } catch (InvalidCsvDataException | DuplicateIncidentException e) {
                logSkippedRow(incidentsFile, i + 2, e);
            }
        }
        LOGGER.info("Loaded " + incidents.size() + " incidents from " + incidentsFile);
        return incidents;
    }

    public synchronized void saveIncidents(Collection<RescueIncident> incidents) throws IOException {
        List<RescueIncident> sorted = new ArrayList<>(incidents);
        sorted.sort(Comparator.comparing(RescueIncident::getIncidentId));

        List<String> rows = new ArrayList<>();
        rows.add(INCIDENTS_HEADER);
        for (RescueIncident incident : sorted) {
            rows.add(toCsvRow(incident));
        }
        writeLines(incidentsFile, rows);
        LOGGER.info("Saved " + sorted.size() + " incidents to " + incidentsFile);
    }

    public synchronized void saveTeams(Collection<RescueTeam> teams) throws IOException {
        List<RescueTeam> sorted = new ArrayList<>(teams);
        sorted.sort(Comparator.comparing(RescueTeam::getTeamId, String.CASE_INSENSITIVE_ORDER));

        List<String> rows = new ArrayList<>();
        rows.add(TEAMS_HEADER);
        for (RescueTeam team : sorted) {
            rows.add(toCsvRow(team));
        }
        writeLines(teamsFile, rows);
        LOGGER.info("Saved " + sorted.size() + " teams to " + teamsFile);
    }

    // Pending incidents are grouped by status, Critical first in each group.
    public synchronized void writeReport(List<RescueIncident> completed, List<RescueIncident> pending)
            throws IOException {
        String generated = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        List<String> lines = new ArrayList<>();
        lines.add("URBAN WILDLIFE RESCUE - RESCUE REPORT");
        lines.add("Generated: " + generated);
        lines.add("Completed incidents: " + completed.size());
        lines.add("Pending incidents: " + pending.size());
        lines.add("");

        lines.add("COMPLETED INCIDENTS");
        addIncidentLines(lines, completed);
        lines.add("");

        lines.add("PENDING INCIDENTS");
        if (pending.isEmpty()) {
            lines.add("  None");
        }
        for (IncidentStatus status : IncidentStatus.values()) {
            List<RescueIncident> group = new ArrayList<>();
            for (RescueIncident incident : pending) {
                if (incident.getStatus() == status) {
                    group.add(incident);
                }
            }
            if (!group.isEmpty()) {
                lines.add(status.name().replace('_', ' ') + " (" + group.size() + ")");
                addIncidentLines(lines, group);
            }
        }
        writeLines(reportFile, lines);
        LOGGER.info("Rescue report written to " + reportFile);
    }

    private RescueTeam parseTeam(String line) throws InvalidCsvDataException {
        List<String> fields = splitCsvLine(line, TEAM_COLUMNS);

        String teamId = required(fields.get(0), "team ID");
        List<String> members = requiredList(fields.get(1), "team members");
        List<String> categories = requiredList(fields.get(2), "animal categories");
        List<String> skills = requiredList(fields.get(3), "skills");
        for (String category : categories) {
            Animal animal;
            try {
                animal = Animal.createAnimal(category);
            } catch (InvalidAnimalTypeException e) {
                throw new InvalidCsvDataException(e.getMessage(), e);
            }
            if (!containsIgnoreCase(skills, animal.getRequiredSkill())) {
                throw new InvalidCsvDataException("Team " + teamId + " handles " + animal.getCategory().toLowerCase()
                        + "s but has no " + animal.getRequiredSkill() + " skill.");
            }
        }
        List<Equipment> equipment = new ArrayList<>();
        for (String name : splitList(fields.get(4))) {
            equipment.add(new Equipment(name));
        }

        // The saved Assigned status is rebuilt from the team's active incidents.
        TeamStatus status = parseEnum(TeamStatus.class, fields.get(5), "team status");
        if (status == TeamStatus.ASSIGNED) {
            status = TeamStatus.AVAILABLE;
        }
        int maxIncidents = parsePositiveInt(fields.get(6), "maximum incidents");

        return new RescueTeam(teamId, members, categories, skills, equipment,
                status, maxIncidents, fields.get(7));
    }

    private RescueIncident parseIncident(String line, Map<String, RescueTeam> teams)
            throws InvalidCsvDataException {
        List<String> fields = splitCsvLine(line, INCIDENT_COLUMNS);

        String incidentId = required(fields.get(0), "incident ID");
        Condition condition = parseEnum(Condition.class, fields.get(2), "condition");
        String location = required(fields.get(3), "location");
        int animalCount = parsePositiveInt(fields.get(4), "animal count");
        boolean immediateDanger = parseBoolean(fields.get(5), "immediate danger");
        Reporter reporter = parseReporter(fields.get(7), fields.get(8));
        if (!fields.get(9).isEmpty()) {
            parseEnum(Priority.class, fields.get(9), "priority");
        }
        IncidentStatus status = parseEnum(IncidentStatus.class, fields.get(10), "status");
        RescueTeam team = findTeam(teams, fields.get(11));
        checkTeamForStatus(status, team);

        RescueIncident incident;
        try {
            incident = new RescueIncident(incidentId, fields.get(1), condition, location,
                    animalCount, immediateDanger, fields.get(6), reporter);
        } catch (InvalidAnimalTypeException e) {
            throw new InvalidCsvDataException(e.getMessage(), e);
        }
        incident.setStatus(status);
        incident.setAssignedTeam(team);
        return incident;
    }

    private Reporter parseReporter(String type, String contact) throws InvalidCsvDataException {
        String identifier = required(contact, "reporter contact");
        switch (type.toUpperCase()) {
            case "PUBLIC":
                return new PublicReporter(identifier);
            case "STAFF":
                return new StaffReporter(identifier);
            default:
                throw new InvalidCsvDataException("Invalid reporter type: " + type + ".");
        }
    }

    private RescueTeam findTeam(Map<String, RescueTeam> teams, String teamId) throws InvalidCsvDataException {
        if (teamId.isEmpty()) {
            return null;
        }
        for (RescueTeam team : teams.values()) {
            if (team.getTeamId().equalsIgnoreCase(teamId)) {
                return team;
            }
        }
        throw new InvalidCsvDataException("Unknown team ID " + teamId + ".");
    }

    // Reported and Pending incidents have no team; all others must have one.
    private void checkTeamForStatus(IncidentStatus status, RescueTeam team) throws InvalidCsvDataException {
        boolean needsTeam = status != IncidentStatus.REPORTED && status != IncidentStatus.PENDING_ASSIGNMENT;
        if (needsTeam && team == null) {
            throw new InvalidCsvDataException("Status " + status + " needs an assigned team.");
        }
        if (!needsTeam && team != null) {
            throw new InvalidCsvDataException("Status " + status + " cannot have an assigned team.");
        }
    }

    private boolean containsIgnoreCase(List<String> values, String target) {
        for (String value : values) {
            if (value.equalsIgnoreCase(target)) {
                return true;
            }
        }
        return false;
    }

    private boolean isActive(IncidentStatus status) {
        return status == IncidentStatus.ASSIGNED || status == IncidentStatus.IN_PROGRESS;
    }

    private String toCsvRow(RescueIncident incident) {
        Priority priority = incident.getPriority();
        RescueTeam team = incident.getAssignedTeam();
        return String.join(",",
                escape(incident.getIncidentId()),
                escape(incident.getAnimal().getCategory()),
                incident.getCondition().name(),
                escape(incident.getLocation()),
                String.valueOf(incident.getAnimalCount()),
                String.valueOf(incident.isImmediateDanger()),
                escape(incident.getSpecialRequirements()),
                incident.getReporter().getReporterType(),
                escape(incident.getReporter().getIdentifier()),
                priority == null ? "" : priority.name(),
                incident.getStatus().name(),
                team == null ? "" : escape(team.getTeamId()));
    }

    private String toCsvRow(RescueTeam team) {
        List<String> equipmentNames = new ArrayList<>();
        for (Equipment item : team.getEquipment()) {
            equipmentNames.add(item.getName());
        }
        return String.join(",",
                escape(team.getTeamId()),
                escape(String.join(LIST_SEPARATOR, team.getMembers())),
                escape(String.join(LIST_SEPARATOR, team.getAnimalCategories())),
                escape(String.join(LIST_SEPARATOR, team.getSkills())),
                escape(String.join(LIST_SEPARATOR, equipmentNames)),
                team.getStatus().name(),
                String.valueOf(team.getMaxIncidents()),
                escape(team.getOperatingArea()));
    }

    // Commas inside double quotes are kept, and "" inside quotes becomes ".
    private List<String> splitCsvLine(String line, int expectedColumns) throws InvalidCsvDataException {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else if (c == '"') {
                    inQuotes = false;
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        if (inQuotes) {
            throw new InvalidCsvDataException("A quoted value is not closed.");
        }
        fields.add(current.toString().trim());

        if (fields.size() != expectedColumns) {
            throw new InvalidCsvDataException("Expected " + expectedColumns
                    + " values but found " + fields.size() + ".");
        }
        return fields;
    }

    // Values with a comma or quote are wrapped in quotes.
    private String escape(String value) {
        if (value.contains(",") || value.contains("\"")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private List<String> splitList(String value) {
        List<String> items = new ArrayList<>();
        for (String item : value.split(LIST_SEPARATOR)) {
            if (!item.isBlank()) {
                items.add(item.trim());
            }
        }
        return items;
    }

    private List<String> requiredList(String value, String field) throws InvalidCsvDataException {
        List<String> items = splitList(value);
        if (items.isEmpty()) {
            throw new InvalidCsvDataException("Missing " + field + ".");
        }
        return items;
    }

    private String required(String value, String field) throws InvalidCsvDataException {
        if (value.isEmpty()) {
            throw new InvalidCsvDataException("Missing " + field + ".");
        }
        return value;
    }

    private int parsePositiveInt(String value, String field) throws InvalidCsvDataException {
        int number;
        try {
            number = Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new InvalidCsvDataException("Invalid " + field + ": " + value + ". Must be a whole number.", e);
        }
        if (number < 1) {
            throw new InvalidCsvDataException("Invalid " + field + ": " + value + ". Must be at least 1.");
        }
        return number;
    }

    private boolean parseBoolean(String value, String field) throws InvalidCsvDataException {
        if (value.equalsIgnoreCase("true")) {
            return true;
        } else if (value.equalsIgnoreCase("false")) {
            return false;
        }
        throw new InvalidCsvDataException("Invalid " + field + ": " + value + ". Must be true or false.");
    }

    private <E extends Enum<E>> E parseEnum(Class<E> type, String value, String field)
            throws InvalidCsvDataException {
        try {
            return Enum.valueOf(type, value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidCsvDataException("Invalid " + field + ": " + value + ".", e);
        }
    }

    // Returns every line after the header.
    private List<String> readDataLines(String file) throws IOException {
        List<String> lines = Files.readAllLines(Path.of(file), StandardCharsets.UTF_8);
        return lines.isEmpty() ? lines : lines.subList(1, lines.size());
    }

    // Writes to a temporary file first so the old file is kept if writing fails.
    private void writeLines(String file, List<String> lines) throws IOException {
        Path target = Path.of(file);
        Path temp = Path.of(file + ".tmp");
        try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException e) {
            Files.deleteIfExists(temp);
            throw e;
        }
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
    }

    private void addIncidentLines(List<String> lines, List<RescueIncident> incidents) {
        if (incidents.isEmpty()) {
            lines.add("  None");
            return;
        }
        List<RescueIncident> sorted = new ArrayList<>(incidents);
        sorted.sort(Comparator.comparing(RescueIncident::getPriority,
                Comparator.nullsLast(Comparator.naturalOrder())));
        for (RescueIncident incident : sorted) {
            lines.add("  " + incident);
        }
    }

    private void logSkippedRow(String file, int lineNumber, Exception e) {
        LOGGER.warning("Skipped line " + lineNumber + " of " + file + ": " + e.getMessage());
    }
}
