package exception;

/**
 * Thrown when a CSV row cannot be read as a valid team or incident.
 */
public class InvalidCsvDataException extends RescueSystemException {

    public InvalidCsvDataException(String message) {
        super(message);
    }

    public InvalidCsvDataException(String message, Throwable cause) {
        super(message, cause);
    }
}
