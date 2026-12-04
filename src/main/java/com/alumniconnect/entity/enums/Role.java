package com.alumniconnect.entity.enums;

public enum Role {
    STUDENT("Student"),
    ALUMNI("Alumni"),
    ADMIN("Administrator");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
