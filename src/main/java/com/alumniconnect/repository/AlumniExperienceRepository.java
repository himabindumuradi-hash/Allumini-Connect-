package com.alumniconnect.repository;

import com.alumniconnect.entity.AlumniExperience;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlumniExperienceRepository extends JpaRepository<AlumniExperience, Long> {
    List<AlumniExperience> findByAlumniProfileIdOrderByStartYearDesc(Long alumniProfileId);
}
