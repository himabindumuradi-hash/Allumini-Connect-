package com.alumniconnect.repository;

import com.alumniconnect.entity.Job;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface JobRepository extends JpaRepository<Job, Long> {

    List<Job> findByAlumniIdOrderByCreatedAtDesc(Long alumniId);

    List<Job> findAllByOrderByCreatedAtDesc();

    @Query("""
            select j from Job j join fetch j.alumni a
            where j.active = true and j.applicationDeadline >= :today
              and (:keyword is null or lower(j.jobTitle) like lower(concat('%', :keyword, '%'))
                   or lower(j.company) like lower(concat('%', :keyword, '%'))
                   or lower(j.jobDescription) like lower(concat('%', :keyword, '%')))
              and (:location is null or lower(j.location) like lower(concat('%', :location, '%')))
              and (:employmentType is null or j.employmentType = :employmentType)
            order by j.createdAt desc
            """)
    List<Job> searchOpenJobs(@Param("keyword") String keyword,
                             @Param("location") String location,
                             @Param("employmentType") String employmentType,
                             @Param("today") LocalDate today);

    List<Job> findTop5ByActiveTrueAndApplicationDeadlineAfterOrderByCreatedAtDesc(LocalDate today);

    long countByActiveTrueAndApplicationDeadlineAfter(LocalDate today);

    long countByAlumniId(Long alumniId);

    @Query("select distinct j.employmentType from Job j where j.employmentType is not null order by j.employmentType")
    List<String> findDistinctEmploymentTypes();
}
