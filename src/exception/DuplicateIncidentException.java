package exception;

/**
 * Thrown when an incident ID is already in use.
 */
public class DuplicateIncidentException extends RescueSystemException {

    public DuplicateIncidentException(String message) {
        super(message);
    }
}
