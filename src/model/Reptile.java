package model;

/**
 * A reptile reported in an incident.
 */
public class Reptile extends Animal {

    @Override
    public String getCategory() {
        return "Reptile";
    }

    @Override
    public String getRequiredSkill() {
        return "reptile handling";
    }
}
