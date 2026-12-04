package com.alumniconnect.repository;

import com.alumniconnect.entity.EventRegistration;
import com.alumniconnect.entity.enums.RegistrationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EventRegistrationRepository extends JpaRepository<EventRegistration, Long> {

    Optional<EventRegistration> findByEventIdAndUserId(Long eventId, Long userId);

    List<EventRegistration> findByEventIdOrderByRegistrationDateAsc(Long eventId);

    List<EventRegistration> findByUserIdOrderByRegistrationDateDesc(Long userId);

    long countByEventIdAndStatus(Long eventId, RegistrationStatus status);

    long countByUserIdAndStatus(Long userId, RegistrationStatus status);

    long countByStatus(RegistrationStatus status);
}
