package service;

import exception.InvalidPriorityException;
import model.Priority;
import model.RescueIncident;

/**
 * Calculates an incident's priority score and maps it to a priority category.
 */
public class PriorityCalculator {

    private static final int DANGER_POINTS = 30;
    private static final int POINTS_PER_ANIMAL = 4;
    private static final int MAX_ANIMAL_POINTS = 20;

    private static final String[] HIGH_RISK_PLACES = {"road", "highway"};
    private static final String[] MEDIUM_RISK_PLACES = {"rooftop", "water"};
    private static final String[] LOW_RISK_PLACES = {"park"};

    public int calculateScore(RescueIncident incident) {
        int score = incident.getCondition().getPoints();
        if (incident.isImmediateDanger()) {
            score += DANGER_POINTS;
        }
        score += Math.min(incident.getAnimalCount() * POINTS_PER_ANIMAL, MAX_ANIMAL_POINTS);
        score += getLocationRisk(incident.getLocation());
        return score;
    }

    public Priority categorise(int score) throws InvalidPriorityException {
        if (score < 0 || score > 100) {
            throw new InvalidPriorityException("Priority score " + score + " is outside 0 to 100.");
        }
        if (score >= 70) {
            return Priority.CRITICAL;
        } else if (score >= 50) {
            return Priority.HIGH;
        } else if (score >= 30) {
            return Priority.MEDIUM;
        }
        return Priority.LOW;
    }

    // Highest matching risk wins; unknown locations score 0.
    private int getLocationRisk(String location) {
        String text = location == null ? "" : location.toLowerCase();
        if (containsAny(text, HIGH_RISK_PLACES)) {
            return 10;
        } else if (containsAny(text, MEDIUM_RISK_PLACES)) {
            return 8;
        } else if (containsAny(text, LOW_RISK_PLACES)) {
            return 3;
        }
        return 0;
    }

    private boolean containsAny(String text, String[] words) {
        for (String word : words) {
            if (text.contains(word)) {
                return true;
            }
        }
        return false;
    }
}
