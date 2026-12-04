package com.alumniconnect.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "student_profiles", indexes = {
        @Index(name = "idx_student_department", columnList = "department"),
        @Index(name = "idx_student_grad_year", columnList = "graduation_year")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentProfile {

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

    @Column(name = "enrollment_number", length = 60)
    private String enrollmentNumber;

    @Column(name = "skills", columnDefinition = "TEXT")
    private String skills;

    @Column(columnDefinition = "TEXT")
    private String bio;

    @Column(name = "career_interests", length = 255)
    private String careerInterests;

    @Column(name = "profile_photo", length = 255)
    private String profilePhoto;

    @Column(length = 30)
    private String phone;

    @Column(name = "linkedin_url", length = 255)
    private String linkedinUrl;

    @Column(length = 120)
    private String location;

    @Column(columnDefinition = "TEXT")
    private String education;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    @Transient
    public String getSkillsCsv() {
        return skills;
    }
}
