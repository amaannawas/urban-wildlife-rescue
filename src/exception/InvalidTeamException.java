package exception;

/**
 * Thrown when team information is invalid or a team ID is not recognised.
 */
public class InvalidTeamException extends RescueSystemException {

    public InvalidTeamException(String message) {
        super(message);
    }
}
