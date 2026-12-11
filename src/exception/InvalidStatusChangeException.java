package exception;

/**
 * Thrown when an incident status change does not follow the allowed order.
 */
public class InvalidStatusChangeException extends RescueSystemException {

    public InvalidStatusChangeException(String message) {
        super(message);
    }
}
