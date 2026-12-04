package com.alumniconnect.entity;

import com.alumniconnect.entity.enums.AccountStatus;
import com.alumniconnect.entity.enums.Role;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_users_role", columnList = "role"),
        @Index(name = "idx_users_status", columnList = "account_status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(nullable = false, length = 100)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_status", nullable = false, length = 20)
    private AccountStatus accountStatus;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private StudentProfile studentProfile;

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private AlumniProfile alumniProfile;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (accountStatus == null) {
            accountStatus = AccountStatus.ACTIVE;
        }
    }

    @Transient
    public String getInitials() {
        if (fullName == null || fullName.isBlank()) {
            return "?";
        }
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return (parts[0].charAt(0) + "" + parts[parts.length - 1].charAt(0)).toUpperCase();
    }

    @Transient
    public String getProfilePhoto() {
        if (role == Role.STUDENT && studentProfile != null) {
            return studentProfile.getProfilePhoto();
        }
        if (role == Role.ALUMNI && alumniProfile != null) {
            return alumniProfile.getProfilePhoto();
        }
        return null;
    }

    @Transient
    public String getHeadline() {
        if (role == Role.ALUMNI && alumniProfile != null) {
            String title = alumniProfile.getJobTitle();
            String company = alumniProfile.getCurrentCompany();
            if (title != null && company != null) {
                return title + " at " + company;
            }
            return title != null ? title : company;
        }
        if (role == Role.STUDENT && studentProfile != null) {
            String dept = studentProfile.getDepartment();
            Integer year = studentProfile.getGraduationYear();
            if (dept != null) {
                return dept + (year != null ? " · Class of " + year : "");
            }
        }
        if (role == Role.ADMIN) {
            return "Platform Administrator";
        }
        return "";
    }

    @Transient
    public boolean isActive() {
        return accountStatus == AccountStatus.ACTIVE;
    }
}
