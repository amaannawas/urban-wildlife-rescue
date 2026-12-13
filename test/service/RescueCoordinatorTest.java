package service;

import exception.InvalidStatusChangeException;
import exception.InvalidTeamException;
import exception.MissingEquipmentException;
import exception.TeamUnavailableException;
import io.FileManager;
import model.Condition;
import model.Equipment;
import model.IncidentStatus;
import model.PublicReporter;
import model.RescueIncident;
import model.RescueTeam;
import model.TeamStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests team search, assignment, team registration and the rescue report.
 */
class RescueCoordinatorTest {

    @TempDir
    Path tempDir;

    private IncidentManager manager;
    private RescueCoordinator coordinator;
    private RescueTeam birdTeam;

    @BeforeEach
    void setUp() throws Exception {
        FileManager fileManager = new FileManager(tempDir.resolve("incidents.csv").toString(),
                tempDir.resolve("teams.csv").toString(), tempDir.resolve("report.txt").toString());
        manager = new IncidentManager(fileManager, new PriorityCalculator());
        coordinator = new RescueCoordinator(manager, new TeamMatcher(), fileManager);
        birdTeam = new RescueTeam("T01", List.of("Nimal"), List.of("Bird"), List.of("bird handling"),
                List.of(new Equipment("Ladder")), TeamStatus.AVAILABLE, 1, "Wellawatte");
        manager.addTeam(birdTeam);
    }

    @AfterEach
    void tearDown() {
        coordinator.shutdown();
        manager.shutdown();
    }

    private String report(String animal, String requirements) throws Exception {
        return manager.reportIncident(animal, Condition.INJURED, "Galle Road, Wellawatte", 1, false,
                requirements, new PublicReporter("0771234567"));
    }

    private RescueTeam newTeam(String id, List<String> skills, TeamStatus status, int max) {
        return new RescueTeam(id, List.of("Kasun"), List.of("Reptile"), skills,
                List.of(new Equipment("Snake hook")), status, max, "Dehiwala");
    }

    @Test
    void assignTeamUpdatesIncidentAndTeam() throws Exception {
        String id = report("Bird", "Ladder");
        assertEquals(1, coordinator.searchTeams(id).size());

        coordinator.assignTeam(id, "T01");
        RescueIncident incident = manager.findIncident(id);
        assertEquals(IncidentStatus.ASSIGNED, incident.getStatus());
        assertEquals(birdTeam, incident.getAssignedTeam());
        assertEquals(1, birdTeam.getCurrentLoad());
        assertEquals(TeamStatus.ASSIGNED, birdTeam.getStatus());
    }

    @Test
    void noSuitableTeamMakesIncidentPending() throws Exception {
        String id = report("Reptile", "Snake hook");
        assertTrue(coordinator.searchTeams(id).isEmpty());
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, manager.findIncident(id).getStatus());
    }

    @Test
    void fullTeamCannotBeAssigned() throws Exception {
        String first = report("Bird", "Ladder");
        String second = report("Bird", "Ladder");
        coordinator.assignTeam(first, "T01");
        assertThrows(TeamUnavailableException.class, () -> coordinator.assignTeam(second, "T01"));
        assertEquals(IncidentStatus.REPORTED, manager.findIncident(second).getStatus());
    }

    @Test
    void wrongTeamCannotBeAssigned() throws Exception {
        String id = report("Reptile", "");
        assertThrows(InvalidTeamException.class, () -> coordinator.assignTeam(id, "T01"));
        assertNull(manager.findIncident(id).getAssignedTeam());
    }

    @Test
    void teamWithoutEquipmentCannotBeAssigned() throws Exception {
        String id = report("Bird", "Ladder, Net");
        assertThrows(MissingEquipmentException.class, () -> coordinator.assignTeam(id, "T01"));
    }

    @Test
    void assignedIncidentCannotBeAssignedAgain() throws Exception {
        String id = report("Bird", "Ladder");
        coordinator.assignTeam(id, "T01");
        assertThrows(InvalidStatusChangeException.class, () -> coordinator.assignTeam(id, "T01"));
    }

    @Test
    void registeredTeamIsMatchedOnRecheck() throws Exception {
        String id = report("Reptile", "Snake hook");
        coordinator.searchTeams(id);

        coordinator.registerTeam(newTeam("T02", List.of("reptile handling"), TeamStatus.AVAILABLE, 2));
        Map<String, List<RescueTeam>> results = coordinator.recheckPendingIncidents();
        assertEquals("T02", results.get(id).get(0).getTeamId());
    }

    @Test
    void invalidTeamIsNotRegistered() {
        assertThrows(InvalidTeamException.class, () ->
                coordinator.registerTeam(newTeam("T02", List.of("bird handling"), TeamStatus.AVAILABLE, 2)));
        assertThrows(InvalidTeamException.class, () ->
                coordinator.registerTeam(newTeam("T03", List.of("reptile handling"), TeamStatus.AVAILABLE, 0)));
        assertThrows(InvalidTeamException.class, () ->
                coordinator.registerTeam(newTeam("T04", List.of("reptile handling"), TeamStatus.ASSIGNED, 2)));
        assertEquals(1, manager.getAllTeams().size());
    }

    @Test
    void reportListsCompletedAndPending() throws Exception {
        String done = report("Bird", "Ladder");
        coordinator.assignTeam(done, "T01");
        manager.updateIncidentStatus(done, "T01", IncidentStatus.IN_PROGRESS);
        manager.updateIncidentStatus(done, "T01", IncidentStatus.COMPLETED);
        report("Reptile", "");

        String summary = coordinator.generateReport();
        assertTrue(summary.contains("Completed: 1"));
        assertTrue(summary.contains("Pending: 1"));
        String report = Files.readString(tempDir.resolve("report.txt"));
        assertTrue(report.contains("COMPLETED INCIDENTS"));
        assertTrue(report.contains(done));
    }
}
