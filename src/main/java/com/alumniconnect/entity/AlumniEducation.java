package com.alumniconnect.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "alumni_educations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlumniEducation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alumni_profile_id", nullable = false)
    private AlumniProfile alumniProfile;

    @Column(nullable = false, length = 160)
    private String institution;

    @Column(length = 160)
    private String degree;

    @Column(name = "field_of_study", length = 160)
    private String fieldOfStudy;

    @Column(name = "start_year")
    private Integer startYear;

    @Column(name = "end_year")
    private Integer endYear;

    @Transient
    public String getPeriod() {
        if (startYear == null && endYear == null) {
            return "";
        }
        return (startYear != null ? startYear : "") + " — " + (endYear != null ? endYear : "");
    }
}
