package com.alumniconnect.repository;

import com.alumniconnect.entity.AlumniEducation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlumniEducationRepository extends JpaRepository<AlumniEducation, Long> {
    List<AlumniEducation> findByAlumniProfileIdOrderByEndYearDesc(Long alumniProfileId);
}
