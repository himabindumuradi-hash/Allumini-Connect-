package com.alumniconnect.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "jobs", indexes = {
        @Index(name = "idx_job_deadline", columnList = "application_deadline"),
        @Index(name = "idx_job_alumni", columnList = "alumni_id"),
        @Index(name = "idx_job_active", columnList = "is_active")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alumni_id", nullable = false)
    private User alumni;

    @Column(name = "job_title", nullable = false, length = 160)
    private String jobTitle;

    @Column(nullable = false, length = 160)
    private String company;

    @Column(nullable = false, length = 160)
    private String location;

    @Column(name = "job_description", nullable = false, columnDefinition = "TEXT")
    private String jobDescription;

    @Column(columnDefinition = "TEXT")
    private String eligibility;

    @Column(name = "employment_type", length = 40)
    private String employmentType;

    @Column(name = "salary_range", length = 80)
    private String salaryRange;

    @Column(name = "application_deadline", nullable = false)
    private LocalDate applicationDeadline;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Builder.Default
    @OneToMany(mappedBy = "job", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<JobApplication> applications = new ArrayList<>();

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (employmentType == null) {
            employmentType = "Full-time";
        }
    }

    @Transient
    public boolean isExpired() {
        return applicationDeadline != null && applicationDeadline.isBefore(LocalDate.now());
    }

    @Transient
    public boolean isOpen() {
        return active && !isExpired();
    }

    @Transient
    public long getDaysLeft() {
        if (applicationDeadline == null) {
            return 0;
        }
        return ChronoUnit.DAYS.between(LocalDate.now(), applicationDeadline);
    }
}
