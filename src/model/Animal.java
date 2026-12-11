package model;

import exception.InvalidAnimalTypeException;

/**
 * Base type for every animal that can be reported in an incident.
 */
public abstract class Animal {

    // Returns a Bird, Reptile or Mammal for the given type name.
    public static Animal createAnimal(String animalType) throws InvalidAnimalTypeException {
        if (animalType == null) {
            throw new InvalidAnimalTypeException("Animal type is missing.");
        }
        switch (animalType.trim().toLowerCase()) {
            case "bird":
                return new Bird();
            case "reptile":
                return new Reptile();
            case "mammal":
                return new Mammal();
            default:
                throw new InvalidAnimalTypeException(
                        "Invalid animal type: " + animalType + ". Use bird, reptile or mammal.");
        }
    }

    public abstract String getCategory();

    public abstract String getRequiredSkill();

    @Override
    public String toString() {
        return getCategory();
    }
}
