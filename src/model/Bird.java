package model;

/**
 * A bird reported in an incident.
 */
public class Bird extends Animal {

    @Override
    public String getCategory() {
        return "Bird";
    }

    @Override
    public String getRequiredSkill() {
        return "bird handling";
    }
}
