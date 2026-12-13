package service;

import exception.InvalidTeamException;
import exception.MissingEquipmentException;
import exception.TeamUnavailableException;
import model.Condition;
import model.Equipment;
import model.PublicReporter;
import model.RescueIncident;
import model.RescueTeam;
import model.TeamStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the team filters, the ranking order and the assignment checks.
 */
class TeamMatcherTest {

    private TeamMatcher matcher;
    private RescueIncident birdIncident;

    @BeforeEach
    void setUp() throws Exception {
        matcher = new TeamMatcher();
        birdIncident = new RescueIncident("INC-0001", "Bird", Condition.INJURED, "Galle Road, Wellawatte",
                1, true, "Ladder", new PublicReporter("0771234567"));
    }

    private RescueTeam team(String id, String category, String skill, String equipment,
                            TeamStatus status, int max, String area) {
        List<Equipment> items = new ArrayList<>();
        for (String name : equipment.split(";")) {
            items.add(new Equipment(name));
        }
        return new RescueTeam(id, List.of("Member"), List.of(category), List.of(skill),
                items, status, max, area);
    }

    private RescueTeam birdTeam(String id, String area) {
        return team(id, "Bird", "bird handling", "Ladder;Net", TeamStatus.AVAILABLE, 2, area);
    }

    @Test
    void suitableTeamIsFound() {
        List<RescueTeam> result = matcher.findSuitableTeams(birdIncident, List.of(birdTeam("T01", "Kotte")));
        assertEquals(1, result.size());
    }

    @Test
    void unavailableTeamIsExcluded() {
        RescueTeam team = team("T01", "Bird", "bird handling", "Ladder", TeamStatus.UNAVAILABLE, 2, "Kotte");
        assertTrue(matcher.findSuitableTeams(birdIncident, List.of(team)).isEmpty());
    }

    @Test
    void fullTeamIsExcluded() {
        RescueTeam team = team("T01", "Bird", "bird handling", "Ladder", TeamStatus.AVAILABLE, 1, "Kotte");
        team.addIncident();
        assertTrue(matcher.findSuitableTeams(birdIncident, List.of(team)).isEmpty());
    }

    @Test
    void assignedTeamWithSpaceIsIncluded() {
        RescueTeam team = birdTeam("T01", "Kotte");
        team.addIncident();
        assertEquals(TeamStatus.ASSIGNED, team.getStatus());
        assertEquals(1, matcher.findSuitableTeams(birdIncident, List.of(team)).size());
    }

    @Test
    void wrongCategoryIsExcluded() {
        RescueTeam team = team("T01", "Mammal", "mammal handling", "Ladder", TeamStatus.AVAILABLE, 2, "Kotte");
        assertTrue(matcher.findSuitableTeams(birdIncident, List.of(team)).isEmpty());
    }

    @Test
    void missingSkillIsExcluded() {
        RescueTeam team = team("T01", "Bird", "mammal handling", "Ladder", TeamStatus.AVAILABLE, 2, "Kotte");
        assertTrue(matcher.findSuitableTeams(birdIncident, List.of(team)).isEmpty());
    }

    @Test
    void missingEquipmentIsExcluded() {
        RescueTeam team = team("T01", "Bird", "bird handling", "Net", TeamStatus.AVAILABLE, 2, "Kotte");
        assertTrue(matcher.findSuitableTeams(birdIncident, List.of(team)).isEmpty());
    }

    @Test
    void teamsAreRankedByLocationThenLoadThenId() {
        RescueTeam busyLocal = birdTeam("T04", "Wellawatte");
        busyLocal.addIncident();
        RescueTeam freeOther = birdTeam("T03", "Kotte");
        RescueTeam busyOther = birdTeam("T01", "Dehiwala");
        busyOther.addIncident();
        RescueTeam freeOtherSecond = birdTeam("T02", "Nugegoda");

        List<RescueTeam> result = matcher.findSuitableTeams(birdIncident,
                List.of(busyOther, freeOther, busyLocal, freeOtherSecond));

        assertEquals("T04", result.get(0).getTeamId());
        assertEquals("T02", result.get(1).getTeamId());
        assertEquals("T03", result.get(2).getTeamId());
        assertEquals("T01", result.get(3).getTeamId());
    }

    @Test
    void validTeamPassesAssignmentCheck() {
        assertDoesNotThrow(() -> matcher.validateAssignment(birdIncident, birdTeam("T01", "Kotte")));
    }

    @Test
    void wrongCategoryThrowsInvalidTeam() {
        RescueTeam team = team("T01", "Mammal", "mammal handling", "Ladder", TeamStatus.AVAILABLE, 2, "Kotte");
        assertThrows(InvalidTeamException.class, () -> matcher.validateAssignment(birdIncident, team));
    }

    @Test
    void unavailableTeamThrowsTeamUnavailable() {
        RescueTeam team = team("T01", "Bird", "bird handling", "Ladder", TeamStatus.UNAVAILABLE, 2, "Kotte");
        assertThrows(TeamUnavailableException.class, () -> matcher.validateAssignment(birdIncident, team));
    }

    @Test
    void fullTeamThrowsTeamUnavailable() {
        RescueTeam team = team("T01", "Bird", "bird handling", "Ladder", TeamStatus.AVAILABLE, 1, "Kotte");
        team.addIncident();
        assertThrows(TeamUnavailableException.class, () -> matcher.validateAssignment(birdIncident, team));
    }

    @Test
    void missingEquipmentThrowsMissingEquipment() {
        RescueTeam team = team("T01", "Bird", "bird handling", "Net", TeamStatus.AVAILABLE, 2, "Kotte");
        assertThrows(MissingEquipmentException.class, () -> matcher.validateAssignment(birdIncident, team));
    }
}
