package exception;

/**
 * Base class for all checked exceptions raised by the rescue system.
 */
public class RescueSystemException extends Exception {

    public RescueSystemException(String message) {
        super(message);
    }
}
