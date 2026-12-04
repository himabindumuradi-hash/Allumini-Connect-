package com.alumniconnect.entity.enums;

public enum ApplicationStatus {
    APPLIED("Applied"),
    UNDER_REVIEW("Under review"),
    SHORTLISTED("Shortlisted"),
    ACCEPTED("Accepted"),
    REJECTED("Not selected");

    private final String label;

    ApplicationStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
