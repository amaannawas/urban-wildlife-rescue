package exception;

/**
 * Thrown when assigning a team that is unavailable or has no spare capacity.
 */
public class TeamUnavailableException extends RescueSystemException {

    public TeamUnavailableException(String message) {
        super(message);
    }
}
