package model;

/**
 * An organisation staff member, identified by their staff ID.
 */
public class StaffReporter extends Reporter {

    private final String staffId;

    public StaffReporter(String staffId) {
        super();
        this.staffId = staffId.trim();
    }

    public String getStaffId() {
        return staffId;
    }

    @Override
    public String getIdentifier() {
        return staffId;
    }

    @Override
    public String getReporterType() {
        return "STAFF";
    }
}
