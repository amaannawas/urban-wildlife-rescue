package model;

/**
 * A named piece of rescue equipment, such as a ladder or an animal carrier.
 */
public class Equipment {

    private final String name;

    public Equipment(String name) {
        this.name = name.trim();
    }

    public String getName() {
        return name;
    }

    public boolean matches(Equipment other) {
        return other != null && name.equalsIgnoreCase(other.name);
    }

    @Override
    public String toString() {
        return name;
    }
}
