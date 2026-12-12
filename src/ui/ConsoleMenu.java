package ui;

import exception.InvalidAnimalTypeException;
import exception.InvalidPriorityException;
import exception.InvalidStatusChangeException;
import exception.InvalidTeamException;
import exception.MissingLocationException;
import exception.RescueSystemException;
import io.FileManager;
import io.LoggerConfig;
import model.Condition;
import model.Equipment;
import model.IncidentStatus;
import model.PublicReporter;
import model.Reporter;
import model.RescueIncident;
import model.RescueTeam;
import model.StaffReporter;
import model.TeamStatus;
import service.IncidentManager;
import service.PriorityCalculator;
import service.RescueCoordinator;
import service.TeamMatcher;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Console user interface and entry point of the application.
 * Lets the user choose a role and shows the menu for that role.
 */
public class ConsoleMenu {

    private static final String INCIDENTS_FILE = "data/incidents.csv";
    private static final String TEAMS_FILE = "data/teams.csv";
    private static final String REPORT_FILE = "data/report.txt";
    private static final String LINE = "------------------------------------------------------------";

    private final Scanner scanner = new Scanner(System.in);
    private final IncidentManager manager;
    private final RescueCoordinator coordinator;

    public static void main(String[] args) {
        LoggerConfig.setup();
        FileManager fileManager = new FileManager(INCIDENTS_FILE, TEAMS_FILE, REPORT_FILE);
        IncidentManager manager = new IncidentManager(fileManager, new PriorityCalculator());
        RescueCoordinator coordinator = new RescueCoordinator(manager, new TeamMatcher(), fileManager);
        new ConsoleMenu(manager, coordinator).start();
    }

    public ConsoleMenu(IncidentManager manager, RescueCoordinator coordinator) {
        this.manager = manager;
        this.coordinator = coordinator;
    }

    public void start() {
        System.out.println(LINE);
        System.out.println("  Urban Wildlife Rescue Coordination System");
        System.out.println(LINE);
        try {
            manager.loadData();
            System.out.println("Loaded " + manager.getAllTeams().size() + " teams and "
                    + manager.getAllIncidentsByPriority().size() + " incidents.");
        } catch (IOException e) {
            System.out.println("Error: could not read the data files (" + e.getMessage() + ").");
            System.out.println("The system will start with the data loaded so far. Saving is disabled.");
        }

        try {
            boolean running = true;
            while (running) {
                System.out.println();
                System.out.println("Who are you?");
                System.out.println("  1. Public reporter");
                System.out.println("  2. Staff reporter");
                System.out.println("  3. Rescue coordinator");
                System.out.println("  4. Rescue team");
                System.out.println("  0. Exit");
                switch (readInt("Choose an option: ", 0, 4)) {
                    case 1 -> publicReporterMenu();
                    case 2 -> staffReporterMenu();
                    case 3 -> coordinatorMenu();
                    case 4 -> rescueTeamMenu();
                    default -> running = false;
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
            System.out.println("Input closed.");
        } finally {
            coordinator.shutdown();
            manager.shutdown();
            System.out.println("Goodbye.");
        }
    }

    private void publicReporterMenu() {
        while (true) {
            System.out.println();
            System.out.println("PUBLIC REPORTER");
            System.out.println("  1. Report an incident");
            System.out.println("  2. View my incident");
            System.out.println("  0. Back");
            int choice = readInt("Choose an option: ", 0, 2);
            if (choice == 0) {
                return;
            }
            if (choice == 1) {
                String contact = readRequired("Your contact details (phone or email): ");
                reportIncident(new PublicReporter(contact));
            } else {
                String incidentId = readRequired("Incident ID: ");
                String contact = readRequired("Contact details used in the report: ");
                viewMyIncident(incidentId, contact);
            }
        }
    }

    private void staffReporterMenu() {
        String staffId = readRequired("Staff ID: ");
        while (true) {
            System.out.println();
            System.out.println("STAFF REPORTER (" + staffId + ")");
            System.out.println("  1. Report an incident");
            System.out.println("  2. View my incident");
            System.out.println("  3. View all incidents");
            System.out.println("  0. Back");
            int choice = readInt("Choose an option: ", 0, 3);
            switch (choice) {
                case 1 -> reportIncident(new StaffReporter(staffId));
                case 2 -> viewMyIncident(readRequired("Incident ID: "), staffId);
                case 3 -> viewAllIncidents(false);
                default -> {
                    return;
                }
            }
        }
    }

    private void coordinatorMenu() {
        while (true) {
            System.out.println();
            System.out.println("RESCUE COORDINATOR");
            System.out.println("  1. View all incidents");
            System.out.println("  2. Assign a rescue team");
            System.out.println("  3. Re-check pending incidents");
            System.out.println("  4. Register a rescue team");
            System.out.println("  5. View all teams");
            System.out.println("  6. Generate rescue report");
            System.out.println("  0. Back");
            int choice = readInt("Choose an option: ", 0, 6);
            switch (choice) {
                case 1 -> viewAllIncidents(true);
                case 2 -> assignTeam();
                case 3 -> recheckPendingIncidents();
                case 4 -> registerTeam();
                case 5 -> viewAllTeams();
                case 6 -> generateReport();
                default -> {
                    return;
                }
            }
        }
    }

    private void rescueTeamMenu() {
        while (true) {
            System.out.println();
            System.out.println("RESCUE TEAM");
            System.out.println("  1. Update incident status");
            System.out.println("  0. Back");
            if (readInt("Choose an option: ", 0, 1) == 0) {
                return;
            }
            updateIncidentStatus();
        }
    }

    // Re-asks only the detail that failed validation, then submits again.
    private void reportIncident(Reporter reporter) {
        String animalType = "";
        Condition condition = Condition.INJURED;
        String location = "";
        int animalCount = 1;
        boolean danger = false;
        String requirements = "";
        boolean askAll = true;

        while (true) {
            if (askAll) {
                System.out.println();
                System.out.println("Enter the incident details.");
                animalType = readText("Animal type (bird, reptile or mammal): ");
                condition = readCondition();
                location = readText("Approximate location: ");
                animalCount = readInt("Number of animals (1-100): ", 1, 100);
                danger = readYesNo("Is the animal in immediate danger? (y/n): ");
                requirements = readText("Special equipment needed, separated by commas (blank if none): ");
                askAll = false;
            }
            try {
                String incidentId = manager.reportIncident(animalType, condition, location,
                        animalCount, danger, requirements, reporter);
                System.out.println("Incident reported. Your incident ID is " + incidentId
                        + ". Keep it to check the status later.");
                return;
            } catch (InvalidAnimalTypeException e) {
                System.out.println("Error: " + e.getMessage());
                animalType = readText("Animal type (bird, reptile or mammal): ");
            } catch (MissingLocationException e) {
                System.out.println("Error: " + e.getMessage());
                location = readText("Approximate location: ");
            } catch (InvalidPriorityException e) {
                System.out.println("Error: " + e.getMessage() + " Please enter the details again.");
                askAll = true;
            } catch (IOException e) {
                System.out.println("Error: the incident could not be saved (" + e.getMessage()
                        + "). No incident ID was created.");
                return;
            }
        }
    }

    private void viewMyIncident(String incidentId, String identifier) {
        RescueIncident incident = manager.viewMyIncident(incidentId, identifier);
        if (incident == null) {
            System.out.println("No incident found with that ID and reporter details.");
        } else {
            System.out.println(reporterView(incident));
        }
    }

    // Priority is only shown to the coordinator.
    private void viewAllIncidents(boolean showPriority) {
        List<RescueIncident> incidents = manager.getAllIncidentsByPriority();
        if (incidents.isEmpty()) {
            System.out.println("No incidents recorded.");
            return;
        }
        System.out.println(LINE);
        for (RescueIncident incident : incidents) {
            System.out.println(showPriority ? incident.toString() : reporterView(incident));
        }
        System.out.println(LINE);
    }

    private void assignTeam() {
        List<RescueIncident> waiting = coordinator.getAssignableIncidents();
        if (waiting.isEmpty()) {
            System.out.println("No incidents are waiting for a team.");
            return;
        }
        System.out.println("Incidents waiting for a team (Critical first):");
        for (RescueIncident incident : waiting) {
            System.out.println("  " + incident);
        }

        String incidentId;
        List<RescueTeam> teams;
        while (true) {
            incidentId = readText("Incident ID (blank to cancel): ");
            if (incidentId.isEmpty()) {
                return;
            }
            try {
                teams = coordinator.searchTeams(incidentId);
                break;
            } catch (InvalidStatusChangeException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (IOException e) {
                System.out.println("Error: the pending status could not be saved (" + e.getMessage() + ").");
                return;
            }
        }

        if (teams.isEmpty()) {
            System.out.println("No suitable team found. Incident " + incidentId.toUpperCase()
                    + " is pending assignment.");
            return;
        }
        System.out.println("Suitable teams (best match first):");
        printTeams(teams);

        while (true) {
            String teamId = readText("Team ID to assign (blank to cancel): ");
            if (teamId.isEmpty()) {
                return;
            }
            try {
                coordinator.assignTeam(incidentId, teamId);
                System.out.println("Team " + teamId.toUpperCase() + " assigned to incident "
                        + incidentId.toUpperCase() + ".");
                return;
            } catch (InvalidStatusChangeException e) {
                System.out.println("Error: " + e.getMessage());
                return;
            } catch (RescueSystemException e) {
                System.out.println("Error: " + e.getMessage() + " Please choose another team.");
            } catch (IOException e) {
                System.out.println("Error: the assignment could not be saved and was undone ("
                        + e.getMessage() + ").");
                return;
            }
        }
    }

    private void recheckPendingIncidents() {
        Map<String, List<RescueTeam>> results = coordinator.recheckPendingIncidents();
        if (results.isEmpty()) {
            System.out.println("No incidents are pending assignment.");
            return;
        }
        boolean anyMatch = false;
        for (Map.Entry<String, List<RescueTeam>> result : results.entrySet()) {
            System.out.println(result.getKey() + ":");
            if (result.getValue().isEmpty()) {
                System.out.println("  still no suitable team");
            } else {
                printTeams(result.getValue());
                anyMatch = true;
            }
        }
        if (anyMatch) {
            System.out.println("Use 'Assign a rescue team' to assign one of these teams.");
        }
    }

    private void registerTeam() {
        System.out.println();
        System.out.println("Enter the team details. Separate multiple values with commas.");
        String teamId;
        while (true) {
            teamId = readText("Team ID (blank to cancel): ");
            if (teamId.isEmpty()) {
                return;
            }
            boolean taken = false;
            for (RescueTeam existing : manager.getAllTeams()) {
                if (existing.getTeamId().equalsIgnoreCase(teamId)) {
                    taken = true;
                }
            }
            if (!taken) {
                break;
            }
            System.out.println("Error: Team ID " + teamId + " already exists. Please enter another ID.");
        }
        List<String> members = readList("Team members: ");
        List<String> categories = readList("Animal categories (bird, reptile, mammal): ");
        List<String> skills = readList("Rescue skills, including bird, reptile or mammal handling for each category: ");
        List<Equipment> equipment = new ArrayList<>();
        for (String name : readList("Equipment (blank if none): ")) {
            equipment.add(new Equipment(name));
        }
        System.out.println("Team status: 1. Available  2. Unavailable");
        TeamStatus status = readInt("Choose a status: ", 1, 2) == 1 ? TeamStatus.AVAILABLE : TeamStatus.UNAVAILABLE;
        int maxIncidents = readInt("Maximum simultaneous incidents (1-20): ", 1, 20);
        String area = readText("Operating area: ");

        RescueTeam team = new RescueTeam(teamId, members, categories, skills, equipment,
                status, maxIncidents, area);
        try {
            coordinator.registerTeam(team);
            System.out.println("Team " + team.getTeamId() + " registered.");
        } catch (InvalidTeamException e) {
            System.out.println("Error: " + e.getMessage() + " The team was not registered.");
        } catch (IOException e) {
            System.out.println("Error: the team could not be saved and was not registered ("
                    + e.getMessage() + ").");
        }
    }

    private void viewAllTeams() {
        List<RescueTeam> teams = manager.getAllTeams();
        if (teams.isEmpty()) {
            System.out.println("No teams registered.");
            return;
        }
        System.out.println(LINE);
        for (RescueTeam team : teams) {
            System.out.println(team);
        }
        System.out.println(LINE);
    }

    private void generateReport() {
        try {
            System.out.println(coordinator.generateReport());
            System.out.println("Full report: " + REPORT_FILE);
        } catch (IOException e) {
            System.out.println("Error: the report could not be written (" + e.getMessage() + ").");
        }
    }

    // An unknown team ID asks again; a wrong status change lets the team choose again.
    private void updateIncidentStatus() {
        String teamId;
        while (true) {
            teamId = readText("Team ID (blank to cancel): ");
            if (teamId.isEmpty()) {
                return;
            }
            try {
                manager.findTeam(teamId);
                break;
            } catch (InvalidTeamException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }

        List<RescueIncident> active = manager.getActiveIncidentsForTeam(teamId);
        if (active.isEmpty()) {
            System.out.println("Team " + teamId.toUpperCase() + " has no active incidents.");
            return;
        }
        System.out.println("Active incidents:");
        for (RescueIncident incident : active) {
            System.out.println("  " + reporterView(incident));
        }

        while (true) {
            String incidentId = readText("Incident ID (blank to cancel): ");
            if (incidentId.isEmpty()) {
                return;
            }
            boolean listed = false;
            for (RescueIncident incident : active) {
                if (incident.getIncidentId().equalsIgnoreCase(incidentId)) {
                    listed = true;
                }
            }
            if (!listed) {
                System.out.println("Error: " + incidentId.toUpperCase() + " is not one of the active incidents above.");
                continue;
            }
            System.out.println("New status: 1. In progress  2. Completed");
            IncidentStatus newStatus = readInt("Choose a status: ", 1, 2) == 1
                    ? IncidentStatus.IN_PROGRESS : IncidentStatus.COMPLETED;
            try {
                manager.updateIncidentStatus(incidentId, teamId, newStatus);
                System.out.println("Incident " + incidentId.toUpperCase() + " is now " + newStatus + ".");
                return;
            } catch (InvalidStatusChangeException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (InvalidTeamException e) {
                System.out.println("Error: " + e.getMessage());
                return;
            } catch (IOException e) {
                System.out.println("Error: the change could not be saved and was undone ("
                        + e.getMessage() + ").");
                return;
            }
        }
    }

    private Condition readCondition() {
        System.out.println("Condition: 1. Injured  2. Trapped  3. Displaced  4. Abandoned");
        return switch (readInt("Choose a condition: ", 1, 4)) {
            case 1 -> Condition.INJURED;
            case 2 -> Condition.TRAPPED;
            case 3 -> Condition.DISPLACED;
            default -> Condition.ABANDONED;
        };
    }

    private void printTeams(List<RescueTeam> teams) {
        for (RescueTeam team : teams) {
            System.out.println("  " + team);
        }
    }

    // Incident details without the priority.
    private String reporterView(RescueIncident incident) {
        RescueTeam team = incident.getAssignedTeam();
        return String.format("%s | %s %s x%d | location: %s | status: %s | team: %s",
                incident.getIncidentId(), incident.getCondition(), incident.getAnimal().getCategory(),
                incident.getAnimalCount(), incident.getLocation(), incident.getStatus(),
                team == null ? "none" : team.getTeamId());
    }

    private String readText(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    private String readRequired(String prompt) {
        while (true) {
            String text = readText(prompt);
            if (!text.isEmpty()) {
                return text;
            }
            System.out.println("This field cannot be empty.");
        }
    }

    private List<String> readList(String prompt) {
        List<String> values = new ArrayList<>();
        for (String part : readText(prompt).split(",")) {
            if (!part.isBlank()) {
                values.add(part.trim());
            }
        }
        return values;
    }

    private int readInt(String prompt, int min, int max) {
        while (true) {
            String text = readText(prompt);
            try {
                int value = Integer.parseInt(text);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException e) {
                // falls through to the message below
            }
            System.out.println("Please enter a whole number from " + min + " to " + max + ".");
        }
    }

    private boolean readYesNo(String prompt) {
        while (true) {
            String text = readText(prompt).toLowerCase();
            if (text.equals("y") || text.equals("yes")) {
                return true;
            }
            if (text.equals("n") || text.equals("no")) {
                return false;
            }
            System.out.println("Please enter y or n.");
        }
    }
}
