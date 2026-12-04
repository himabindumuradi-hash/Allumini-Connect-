package com.alumniconnect.entity;

import com.alumniconnect.entity.enums.VerificationStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "alumni_profiles", indexes = {
        @Index(name = "idx_alumni_department", columnList = "department"),
        @Index(name = "idx_alumni_grad_year", columnList = "graduation_year"),
        @Index(name = "idx_alumni_company", columnList = "current_company"),
        @Index(name = "idx_alumni_verification", columnList = "verification_status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlumniProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(length = 120)
    private String department;

    @Column(name = "graduation_year")
    private Integer graduationYear;

    @Column(name = "current_company", length = 160)
    private String currentCompany;

    @Column(name = "job_title", length = 160)
    private String jobTitle;

    @Column(name = "experience_years")
    private Integer experienceYears;

    @Column(name = "skills", columnDefinition = "TEXT")
    private String skills;

    @Column(columnDefinition = "TEXT")
    private String bio;

    @Column(name = "profile_photo", length = 255)
    private String profilePhoto;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 20)
    private VerificationStatus verificationStatus;

    @Column(length = 30)
    private String phone;

    @Column(name = "linkedin_url", length = 255)
    private String linkedinUrl;

    @Column(length = 120)
    private String location;

    @Column(columnDefinition = "TEXT")
    private String education;

    @Column(name = "mentoring_available", nullable = false)
    private boolean mentoringAvailable;

    @Column(name = "mentorship_areas", length = 255)
    private String mentorshipAreas;

    @Builder.Default
    @OneToMany(mappedBy = "alumniProfile", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("startYear DESC")
    private List<AlumniExperience> experiences = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "alumniProfile", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("endYear DESC")
    private List<AlumniEducation> educations = new ArrayList<>();

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
        if (verificationStatus == null) {
            verificationStatus = VerificationStatus.PENDING;
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    @Transient
    public boolean isVerified() {
        return verificationStatus == VerificationStatus.VERIFIED;
    }
}
