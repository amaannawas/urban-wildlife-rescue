package exception;

/**
 * Thrown when assigning a team that lacks the equipment the incident needs.
 */
public class MissingEquipmentException extends RescueSystemException {

    public MissingEquipmentException(String message) {
        super(message);
    }
}
