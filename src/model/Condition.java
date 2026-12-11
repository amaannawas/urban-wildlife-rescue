package model;

/**
 * Condition of the animal when it was reported, with its priority points.
 */
public enum Condition {
    INJURED(40),
    TRAPPED(30),
    DISPLACED(15),
    ABANDONED(20);

    private final int points;

    Condition(int points) {
        this.points = points;
    }

    public int getPoints() {
        return points;
    }
}
