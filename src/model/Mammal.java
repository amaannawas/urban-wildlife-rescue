package model;

/**
 * A mammal reported in an incident.
 */
public class Mammal extends Animal {

    @Override
    public String getCategory() {
        return "Mammal";
    }

    @Override
    public String getRequiredSkill() {
        return "mammal handling";
    }
}
