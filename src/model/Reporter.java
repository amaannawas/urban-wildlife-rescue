package model;

/**
 * The person who reported an incident.
 */
public abstract class Reporter {

    protected Reporter() {
    }

    public abstract String getIdentifier();

    public abstract String getReporterType();

    @Override
    public String toString() {
        return getReporterType() + " (" + getIdentifier() + ")";
    }
}
