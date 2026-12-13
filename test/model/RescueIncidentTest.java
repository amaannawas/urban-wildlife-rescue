package model;

import exception.InvalidAnimalTypeException;
import exception.InvalidStatusChangeException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests incident creation, status changes and team workload changes.
 */
class RescueIncidentTest {

    private RescueIncident incident;
    private RescueTeam team;

    @BeforeEach
    void setUp() throws Exception {
        incident = new RescueIncident("INC-0001", "reptile", Condition.TRAPPED, " Storm drain, Dehiwala ",
                1, false, "Snake hook, Gloves", new StaffReporter("STF-014"));
        team = new RescueTeam("T02", List.of("Ruwan"), List.of("Reptile"), List.of("reptile handling"),
                List.of(new Equipment("Snake hook"), new Equipment("Gloves")), TeamStatus.AVAILABLE, 2, "Dehiwala");
    }

    @Test
    void newIncidentIsReported() {
        assertEquals(IncidentStatus.REPORTED, incident.getStatus());
        assertInstanceOf(Reptile.class, incident.getAnimal());
        assertEquals("Storm drain, Dehiwala", incident.getLocation());
        assertEquals(2, incident.getRequiredEquipment().size());
    }

    @Test
    void invalidAnimalTypeThrows() {
        assertThrows(InvalidAnimalTypeException.class, () -> new RescueIncident("INC-0002", "Fish",
                Condition.INJURED, "Beira Lake", 1, false, "", new PublicReporter("0771234567")));
    }

    @Test
    void fullStatusFlowIsAllowed() throws Exception {
        incident.updateStatus(IncidentStatus.PENDING_ASSIGNMENT);
        incident.assignTeam(team);
        assertEquals(IncidentStatus.ASSIGNED, incident.getStatus());
        incident.updateStatus(IncidentStatus.IN_PROGRESS);
        incident.updateStatus(IncidentStatus.COMPLETED);
        assertEquals(IncidentStatus.COMPLETED, incident.getStatus());
    }

    @Test
    void skippingAStatusThrows() {
        assertThrows(InvalidStatusChangeException.class, () -> incident.updateStatus(IncidentStatus.IN_PROGRESS));
        assertThrows(InvalidStatusChangeException.class, () -> incident.updateStatus(IncidentStatus.COMPLETED));
        assertEquals(IncidentStatus.REPORTED, incident.getStatus());
    }

    @Test
    void completedIncidentCannotChange() throws Exception {
        incident.assignTeam(team);
        incident.updateStatus(IncidentStatus.IN_PROGRESS);
        incident.updateStatus(IncidentStatus.COMPLETED);
        assertThrows(InvalidStatusChangeException.class, () -> incident.updateStatus(IncidentStatus.IN_PROGRESS));
        assertThrows(InvalidStatusChangeException.class, () -> incident.updateStatus(IncidentStatus.REPORTED));
    }

    @Test
    void ownerCheckIgnoresCase() {
        assertTrue(incident.isOwnedBy("stf-014"));
        assertFalse(incident.isOwnedBy("STF-999"));
    }

    @Test
    void teamStatusFollowsWorkload() {
        team.addIncident();
        team.addIncident();
        assertEquals(TeamStatus.ASSIGNED, team.getStatus());
        assertFalse(team.hasCapacity());
        team.releaseIncident();
        assertTrue(team.hasCapacity());
        team.releaseIncident();
        assertEquals(TeamStatus.AVAILABLE, team.getStatus());
        assertEquals(0, team.getCurrentLoad());
    }
}
