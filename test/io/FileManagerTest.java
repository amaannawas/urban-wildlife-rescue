package io;

import model.Condition;
import model.Equipment;
import model.IncidentStatus;
import model.PublicReporter;
import model.RescueIncident;
import model.RescueTeam;
import model.StaffReporter;
import model.TeamStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests CSV saving and loading, bad row handling and missing files.
 */
class FileManagerTest {

    private static final String TEAMS_HEADER =
            "teamId,members,animalCategories,skills,equipment,status,maxIncidents,operatingArea";
    private static final String INCIDENTS_HEADER = "incidentId,animalType,condition,location,animalCount,"
            + "immediateDanger,specialRequirements,reporterType,reporterContact,priority,status,assignedTeamId";

    @TempDir
    Path tempDir;

    private Path incidentsFile;
    private Path teamsFile;
    private FileManager fileManager;

    @BeforeEach
    void setUp() {
        incidentsFile = tempDir.resolve("incidents.csv");
        teamsFile = tempDir.resolve("teams.csv");
        fileManager = new FileManager(incidentsFile.toString(), teamsFile.toString(),
                tempDir.resolve("report.txt").toString());
    }

    private Map<String, RescueTeam> teamMap(List<RescueTeam> teams) {
        Map<String, RescueTeam> map = new HashMap<>();
        for (RescueTeam team : teams) {
            map.put(team.getTeamId().toUpperCase(), team);
        }
        return map;
    }

    @Test
    void savedDataLoadsBackTheSame() throws Exception {
        RescueTeam team = new RescueTeam("T01", List.of("Nimal Perera", "Ayesha Fernando"), List.of("Bird"),
                List.of("bird handling"), List.of(new Equipment("Ladder"), new Equipment("Net")),
                TeamStatus.AVAILABLE, 3, "Colombo 07");
        RescueIncident incident = new RescueIncident("INC-0001", "Bird", Condition.INJURED,
                "Galle Road, \"near\" the bus stop", 2, true, "Ladder, Net", new StaffReporter("STF-014"));
        incident.assignTeam(team);
        team.addIncident();

        fileManager.saveTeams(List.of(team));
        fileManager.saveIncidents(List.of(incident));

        List<RescueTeam> teams = fileManager.loadTeams();
        List<RescueIncident> incidents = fileManager.loadIncidents(teamMap(teams));
        RescueTeam loadedTeam = teams.get(0);
        RescueIncident loaded = incidents.get(0);

        assertEquals(2, loadedTeam.getMembers().size());
        assertEquals(2, loadedTeam.getEquipment().size());
        assertEquals("Colombo 07", loadedTeam.getOperatingArea());
        assertEquals("Galle Road, \"near\" the bus stop", loaded.getLocation());
        assertEquals("Ladder, Net", loaded.getSpecialRequirements());
        assertEquals(IncidentStatus.ASSIGNED, loaded.getStatus());
        assertEquals("STF-014", loaded.getReporter().getIdentifier());
        assertEquals(loadedTeam, loaded.getAssignedTeam());
        assertEquals(1, loadedTeam.getCurrentLoad());
        assertEquals(TeamStatus.ASSIGNED, loadedTeam.getStatus());
    }

    @Test
    void badTeamRowsAreSkipped() throws Exception {
        Files.write(teamsFile, List.of(TEAMS_HEADER,
                "T01,Nimal,Bird,bird handling,Net,AVAILABLE,2,Kotte",
                "T01,Kasun,Bird,bird handling,Net,AVAILABLE,2,Kotte",
                "T02,Ravi,Fish,fish handling,Net,AVAILABLE,2,Kotte",
                "T03,Sahan,Bird,mammal handling,Net,AVAILABLE,2,Kotte",
                "T04,Dilani,Bird,bird handling,Net,AVAILABLE,0,Kotte",
                "T05,Imran,Bird,bird handling,Net,AVAILABLE,2"));
        List<RescueTeam> teams = fileManager.loadTeams();
        assertEquals(1, teams.size());
        assertEquals("T01", teams.get(0).getTeamId());
    }

    @Test
    void badIncidentRowsAreSkipped() throws Exception {
        RescueTeam team = new RescueTeam("T01", List.of("Nimal"), List.of("Bird"), List.of("bird handling"),
                List.of(), TeamStatus.AVAILABLE, 1, "Kotte");
        Files.write(incidentsFile, List.of(INCIDENTS_HEADER,
                "INC-0001,Bird,INJURED,Kotte,1,true,,PUBLIC,0771234567,CRITICAL,ASSIGNED,T01",
                "INC-0001,Bird,INJURED,Kotte,1,true,,PUBLIC,0771234567,CRITICAL,REPORTED,",
                "INC-0002,Dragon,INJURED,Kotte,1,true,,PUBLIC,0771234567,,REPORTED,",
                "INC-0003,Bird,INJURED,,1,true,,PUBLIC,0771234567,,REPORTED,",
                "INC-0004,Bird,INJURED,Kotte,zero,true,,PUBLIC,0771234567,,REPORTED,",
                "INC-0005,Bird,INJURED,Kotte,1,true,,PUBLIC,0771234567,URGENT,REPORTED,",
                "INC-0006,Bird,INJURED,Kotte,1,true,,PUBLIC,0771234567,,ASSIGNED,",
                "INC-0007,Bird,INJURED,Kotte,1,true,,PUBLIC,0771234567,,ASSIGNED,T01",
                "INC-0008,Bird,INJURED,Kotte,1,true,,PUBLIC,0771234567,,REPORTED,T99",
                "INC-0009,Bird,INJURED,\"Kotte,1,true,,PUBLIC,0771234567,,REPORTED,"));
        List<RescueIncident> incidents = fileManager.loadIncidents(teamMap(List.of(team)));
        assertEquals(1, incidents.size());
        assertEquals("INC-0001", incidents.get(0).getIncidentId());
        assertEquals(1, team.getCurrentLoad());
    }

    @Test
    void missingFileThrows() {
        assertThrows(IOException.class, () -> fileManager.loadTeams());
        assertThrows(IOException.class, () -> fileManager.loadIncidents(new HashMap<>()));
    }

    @Test
    void saveLeavesNoTemporaryFile() throws Exception {
        RescueIncident incident = new RescueIncident("INC-0001", "Mammal", Condition.ABANDONED, "Park",
                1, false, "", new PublicReporter("0771234567"));
        fileManager.saveIncidents(List.of(incident));
        assertEquals(2, Files.readAllLines(incidentsFile).size());
        assertFalse(Files.exists(tempDir.resolve("incidents.csv.tmp")));
    }
}
