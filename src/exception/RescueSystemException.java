package exception;

/**
 * Base class for all checked exceptions raised by the rescue system.
 */
public abstract class RescueSystemException extends Exception {

    public RescueSystemException(String message) {
        super(message);
    }

    public RescueSystemException(String message, Throwable cause) {
        super(message, cause);
    }
}
