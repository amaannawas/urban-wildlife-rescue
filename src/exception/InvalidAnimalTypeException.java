package exception;

/**
 * Thrown when the animal type is not a bird, reptile or mammal.
 */
public class InvalidAnimalTypeException extends RescueSystemException {

    public InvalidAnimalTypeException(String message) {
        super(message);
    }
}
