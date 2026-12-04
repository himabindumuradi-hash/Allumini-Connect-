package com.alumniconnect.repository;

import com.alumniconnect.entity.MentorshipRequest;
import com.alumniconnect.entity.enums.RequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MentorshipRequestRepository extends JpaRepository<MentorshipRequest, Long> {

    List<MentorshipRequest> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    List<MentorshipRequest> findByAlumniIdOrderByCreatedAtDesc(Long alumniId);

    boolean existsByStudentIdAndAlumniIdAndStatus(Long studentId, Long alumniId, RequestStatus status);

    long countByAlumniIdAndStatus(Long alumniId, RequestStatus status);

    long countByStatus(RequestStatus status);

    long countByStudentIdAndStatus(Long studentId, RequestStatus status);

    long countByAlumniId(Long alumniId);
}
