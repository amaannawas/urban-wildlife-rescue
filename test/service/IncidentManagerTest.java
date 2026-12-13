package service;

import exception.InvalidAnimalTypeException;
import exception.InvalidStatusChangeException;
import exception.InvalidTeamException;
import exception.MissingLocationException;
import io.FileManager;
import model.Condition;
import model.Equipment;
import model.IncidentStatus;
import model.Priority;
import model.PublicReporter;
import model.RescueIncident;
import model.RescueTeam;
import model.StaffReporter;
import model.TeamStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests reporting, viewing, status updates and team storage in IncidentManager.
 */
class IncidentManagerTest {

    @TempDir
    Path tempDir;

    private IncidentManager manager;
    private RescueTeam team;

    @BeforeEach
    void setUp() throws Exception {
        FileManager fileManager = new FileManager(tempDir.resolve("incidents.csv").toString(),
                tempDir.resolve("teams.csv").toString(), tempDir.resolve("report.txt").toString());
        manager = new IncidentManager(fileManager, new PriorityCalculator());
        team = new RescueTeam("T01", List.of("Nimal"), List.of("Bird"), List.of("bird handling"),
                List.of(new Equipment("Ladder")), TeamStatus.AVAILABLE, 2, "Wellawatte");
        manager.addTeam(team);
    }

    @AfterEach
    void tearDown() {
        manager.shutdown();
    }

    private String reportBird() throws Exception {
        return manager.reportIncident("Bird", Condition.INJURED, "Galle Road, Wellawatte", 1, true,
                "Ladder", new PublicReporter("0771234567"));
    }

    @Test
    void reportGivesIdAndPriority() throws Exception {
        String id = reportBird();
        RescueIncident incident = manager.findIncident(id);
        assertEquals("INC-0001", id);
        assertEquals(84, incident.getPriorityScore());
        assertEquals(Priority.CRITICAL, incident.getPriority());
        assertEquals(IncidentStatus.REPORTED, incident.getStatus());
    }

    @Test
    void idsAreSequential() throws Exception {
        assertEquals("INC-0001", reportBird());
        assertEquals("INC-0002", reportBird());
    }

    @Test
    void missingLocationThrows() {
        assertThrows(MissingLocationException.class, () -> manager.reportIncident("Bird", Condition.INJURED,
                "  ", 1, false, "", new PublicReporter("0771234567")));
        assertTrue(manager.getAllIncidentsByPriority().isEmpty());
    }

    @Test
    void invalidAnimalTypeThrows() {
        assertThrows(InvalidAnimalTypeException.class, () -> manager.reportIncident("Dragon", Condition.INJURED,
                "Kotte", 1, false, "", new PublicReporter("0771234567")));
    }

    @Test
    void reporterCanOnlyViewOwnIncident() throws Exception {
        String id = reportBird();
        assertNotNull(manager.viewMyIncident(id, "0771234567"));
        assertNull(manager.viewMyIncident(id, "0779999999"));
        assertNull(manager.viewMyIncident("INC-9999", "0771234567"));
    }

    @Test
    void incidentsAreListedCriticalFirst() throws Exception {
        String low = manager.reportIncident("Mammal", Condition.DISPLACED, "Garden", 1, false, "",
                new StaffReporter("STF-001"));
        String critical = reportBird();
        List<RescueIncident> list = manager.getAllIncidentsByPriority();
        assertEquals(critical, list.get(0).getIncidentId());
        assertEquals(low, list.get(1).getIncidentId());
    }

    @Test
    void duplicateTeamIdThrows() {
        RescueTeam copy = new RescueTeam("t01", List.of("Kasun"), List.of("Bird"), List.of("bird handling"),
                List.of(), TeamStatus.AVAILABLE, 1, "Kotte");
        assertThrows(InvalidTeamException.class, () -> manager.addTeam(copy));
    }

    @Test
    void unknownTeamThrows() {
        assertThrows(InvalidTeamException.class, () -> manager.findTeam("T99"));
    }

    @Test
    void completingIncidentReleasesTeam() throws Exception {
        String id = reportBird();
        manager.findIncident(id).assignTeam(team);
        team.addIncident();

        manager.updateIncidentStatus(id, "T01", IncidentStatus.IN_PROGRESS);
        assertEquals(1, team.getCurrentLoad());
        manager.updateIncidentStatus(id, "T01", IncidentStatus.COMPLETED);
        assertEquals(0, team.getCurrentLoad());
        assertEquals(TeamStatus.AVAILABLE, team.getStatus());
    }

    @Test
    void updatingIncidentOfAnotherTeamThrows() throws Exception {
        String id = reportBird();
        assertThrows(InvalidStatusChangeException.class,
                () -> manager.updateIncidentStatus(id, "T01", IncidentStatus.IN_PROGRESS));
    }

    @Test
    void failedLoadBlocksSaving() throws Exception {
        FileManager missing = new FileManager(tempDir.resolve("none.csv").toString(),
                tempDir.resolve("none-teams.csv").toString(), tempDir.resolve("report.txt").toString());
        IncidentManager blocked = new IncidentManager(missing, new PriorityCalculator());
        try {
            assertThrows(IOException.class, blocked::loadData);
            assertThrows(IOException.class, () -> blocked.reportIncident("Bird", Condition.INJURED,
                    "Kotte", 1, false, "", new PublicReporter("0771234567")));
            assertTrue(blocked.getAllIncidentsByPriority().isEmpty());
        } finally {
            blocked.shutdown();
        }
    }
}
