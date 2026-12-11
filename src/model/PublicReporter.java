package model;

/**
 * A member of the public, identified by the contact details given in the report.
 */
public class PublicReporter extends Reporter {

    private final String contactDetails;

    public PublicReporter(String contactDetails) {
        super();
        this.contactDetails = contactDetails.trim();
    }

    public String getContactDetails() {
        return contactDetails;
    }

    @Override
    public String getIdentifier() {
        return contactDetails;
    }

    @Override
    public String getReporterType() {
        return "PUBLIC";
    }
}
