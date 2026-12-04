package com.alumniconnect.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "alumni_experiences")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlumniExperience {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alumni_profile_id", nullable = false)
    private AlumniProfile alumniProfile;

    @Column(nullable = false, length = 160)
    private String company;

    @Column(name = "job_title", nullable = false, length = 160)
    private String jobTitle;

    @Column(name = "start_year")
    private Integer startYear;

    @Column(name = "end_year")
    private Integer endYear;

    @Column(name = "is_current", nullable = false)
    private boolean current;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Transient
    public String getPeriod() {
        String start = startYear != null ? String.valueOf(startYear) : "—";
        String end = current ? "Present" : (endYear != null ? String.valueOf(endYear) : "—");
        return start + " — " + end;
    }
}
