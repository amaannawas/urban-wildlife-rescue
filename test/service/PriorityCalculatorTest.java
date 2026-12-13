package service;

import exception.InvalidPriorityException;
import model.Condition;
import model.Priority;
import model.PublicReporter;
import model.RescueIncident;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests the priority score rules and the score to category mapping.
 */
class PriorityCalculatorTest {

    private PriorityCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new PriorityCalculator();
    }

    private RescueIncident incident(Condition condition, String location, int count, boolean danger) throws Exception {
        return new RescueIncident("INC-0001", "Bird", condition, location, count, danger, "",
                new PublicReporter("0771234567"));
    }

    @Test
    void conditionPointsAreAdded() throws Exception {
        assertEquals(40 + 4, calculator.calculateScore(incident(Condition.INJURED, "Garden", 1, false)));
        assertEquals(30 + 4, calculator.calculateScore(incident(Condition.TRAPPED, "Garden", 1, false)));
        assertEquals(20 + 4, calculator.calculateScore(incident(Condition.ABANDONED, "Garden", 1, false)));
        assertEquals(15 + 4, calculator.calculateScore(incident(Condition.DISPLACED, "Garden", 1, false)));
    }

    @Test
    void immediateDangerAddsThirty() throws Exception {
        int without = calculator.calculateScore(incident(Condition.TRAPPED, "Garden", 1, false));
        int with = calculator.calculateScore(incident(Condition.TRAPPED, "Garden", 1, true));
        assertEquals(30, with - without);
    }

    @Test
    void animalPointsAreCappedAtTwenty() throws Exception {
        assertEquals(15 + 20, calculator.calculateScore(incident(Condition.DISPLACED, "Garden", 5, false)));
        assertEquals(15 + 20, calculator.calculateScore(incident(Condition.DISPLACED, "Garden", 12, false)));
    }

    @Test
    void locationRiskIsAdded() throws Exception {
        assertEquals(15 + 4 + 10, calculator.calculateScore(incident(Condition.DISPLACED, "Galle Road", 1, false)));
        assertEquals(15 + 4 + 8, calculator.calculateScore(incident(Condition.DISPLACED, "Office rooftop", 1, false)));
        assertEquals(15 + 4 + 3, calculator.calculateScore(incident(Condition.DISPLACED, "Viharamahadevi Park", 1, false)));
        assertEquals(15 + 4, calculator.calculateScore(incident(Condition.DISPLACED, "Garden", 1, false)));
    }

    @Test
    void highestLocationRiskWins() throws Exception {
        assertEquals(15 + 4 + 10, calculator.calculateScore(incident(Condition.DISPLACED, "Park near highway", 1, false)));
    }

    @Test
    void maximumScoreIsHundred() throws Exception {
        int score = calculator.calculateScore(incident(Condition.INJURED, "Highway", 10, true));
        assertEquals(100, score);
        assertEquals(Priority.CRITICAL, calculator.categorise(score));
    }

    @Test
    void categoryBoundaries() throws Exception {
        assertEquals(Priority.LOW, calculator.categorise(0));
        assertEquals(Priority.LOW, calculator.categorise(29));
        assertEquals(Priority.MEDIUM, calculator.categorise(30));
        assertEquals(Priority.MEDIUM, calculator.categorise(49));
        assertEquals(Priority.HIGH, calculator.categorise(50));
        assertEquals(Priority.HIGH, calculator.categorise(69));
        assertEquals(Priority.CRITICAL, calculator.categorise(70));
        assertEquals(Priority.CRITICAL, calculator.categorise(100));
    }

    @Test
    void scoreOutsideRangeThrows() {
        assertThrows(InvalidPriorityException.class, () -> calculator.categorise(-1));
        assertThrows(InvalidPriorityException.class, () -> calculator.categorise(101));
    }
}
