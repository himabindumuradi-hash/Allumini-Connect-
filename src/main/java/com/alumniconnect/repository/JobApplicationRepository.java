package com.alumniconnect.repository;

import com.alumniconnect.entity.JobApplication;
import com.alumniconnect.entity.enums.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    List<JobApplication> findByStudentIdOrderByAppliedAtDesc(Long studentId);

    List<JobApplication> findByJobIdOrderByAppliedAtDesc(Long jobId);

    boolean existsByJobIdAndStudentId(Long jobId, Long studentId);

    Optional<JobApplication> findByJobIdAndStudentId(Long jobId, Long studentId);

    Optional<JobApplication> findByResumePath(String resumePath);

    long countByJobId(Long jobId);

    long countByStudentId(Long studentId);

    long countByApplicationStatus(ApplicationStatus status);

    long countByJobAlumniId(Long alumniId);

    List<JobApplication> findTop5ByJobAlumniIdOrderByAppliedAtDesc(Long alumniId);

    @Query("select count(a) from JobApplication a where a.job.alumni.id = :alumniId and a.applicationStatus = :status")
    long countForAlumniByStatus(@Param("alumniId") Long alumniId, @Param("status") ApplicationStatus status);
}
