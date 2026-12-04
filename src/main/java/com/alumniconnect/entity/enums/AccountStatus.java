package com.alumniconnect.entity.enums;

public enum AccountStatus {
    ACTIVE,
    INACTIVE;

    public boolean isActive() {
        return this == ACTIVE;
    }
}
