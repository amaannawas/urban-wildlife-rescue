package service;

import exception.TeamUnavailableException;
import io.FileManager;
import model.Condition;
import model.Equipment;
import model.IncidentStatus;
import model.PublicReporter;
import model.RescueIncident;
import model.RescueTeam;
import model.TeamStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that many reports and assignments made at the same time keep the data correct.
 */
class ConcurrencyTest {

    private static final int REPORTS = 200;

    @TempDir
    Path tempDir;

    private FileManager newFileManager() {
        return new FileManager(tempDir.resolve("incidents.csv").toString(),
                tempDir.resolve("teams.csv").toString(), tempDir.resolve("report.txt").toString());
    }

    private <T> List<Future<T>> runAll(List<Callable<T>> tasks) throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(10);
        List<Future<T>> results = pool.invokeAll(tasks);
        pool.shutdown();
        assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS));
        return results;
    }

    @Test
    void concurrentReportsGetUniqueIds() throws Exception {
        IncidentManager manager = new IncidentManager(newFileManager(), new PriorityCalculator());
        List<Callable<String>> tasks = new ArrayList<>();
        for (int i = 0; i < REPORTS; i++) {
            String contact = "07700000" + i;
            tasks.add(() -> manager.reportIncident("Bird", Condition.INJURED, "Kotte", 1, false, "",
                    new PublicReporter(contact)));
        }

        Set<String> ids = new HashSet<>();
        for (Future<String> result : runAll(tasks)) {
            ids.add(result.get());
        }
        assertEquals(REPORTS, ids.size());
        assertEquals(REPORTS, manager.getAllIncidentsByPriority().size());

        FileManager reloaded = newFileManager();
        assertEquals(REPORTS, reloaded.loadIncidents(new HashMap<>()).size());
        manager.shutdown();
    }

    @Test
    void concurrentPriorityAssessmentScoresEveryIncident() throws Exception {
        IncidentManager manager = new IncidentManager(newFileManager(), new PriorityCalculator());
        List<RescueIncident> list = new ArrayList<>();
        for (int i = 1; i <= REPORTS; i++) {
            list.add(new RescueIncident(String.format("INC-%04d", i), "Mammal", Condition.TRAPPED, "Park",
                    1, false, "", new PublicReporter("0771234567")));
        }
        manager.assessPrioritiesConcurrently(list);
        for (RescueIncident incident : list) {
            assertNotNull(incident.getPriority());
            assertEquals(37, incident.getPriorityScore());
        }
        manager.shutdown();
    }

    @Test
    void concurrentAssignmentsDoNotOverloadTeam() throws Exception {
        FileManager fileManager = newFileManager();
        IncidentManager manager = new IncidentManager(fileManager, new PriorityCalculator());
        RescueCoordinator coordinator = new RescueCoordinator(manager, new TeamMatcher(), fileManager);
        RescueTeam team = new RescueTeam("T01", List.of("Nimal"), List.of("Bird"), List.of("bird handling"),
                List.of(new Equipment("Ladder")), TeamStatus.AVAILABLE, 3, "Kotte");
        manager.addTeam(team);

        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            String id = manager.reportIncident("Bird", Condition.INJURED, "Kotte", 1, false, "Ladder",
                    new PublicReporter("0771234567"));
            tasks.add(() -> {
                coordinator.assignTeam(id, "T01");
                return true;
            });
        }

        int assigned = 0;
        for (Future<Boolean> result : runAll(tasks)) {
            try {
                result.get();
                assigned++;
            } catch (ExecutionException e) {
                assertInstanceOf(TeamUnavailableException.class, e.getCause());
            }
        }
        long assignedIncidents = manager.getAllIncidentsByPriority().stream()
                .filter(incident -> incident.getStatus() == IncidentStatus.ASSIGNED).count();
        assertEquals(3, assigned);
        assertEquals(3, assignedIncidents);
        assertEquals(3, team.getCurrentLoad());

        coordinator.shutdown();
        manager.shutdown();
    }
}
