package exception;

/**
 * Thrown when a priority score cannot be calculated or is out of range.
 */
public class InvalidPriorityException extends RescueSystemException {

    public InvalidPriorityException(String message) {
        super(message);
    }
}
