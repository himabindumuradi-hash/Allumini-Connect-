package com.alumniconnect.entity.enums;

public enum VerificationStatus {
    PENDING("Pending review"),
    VERIFIED("Verified alumni"),
    REJECTED("Verification rejected");

    private final String label;

    VerificationStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
