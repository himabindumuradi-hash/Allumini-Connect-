package com.alumniconnect.service;

import com.alumniconnect.dto.DashboardStats;
import com.alumniconnect.entity.enums.*;
import com.alumniconnect.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AdminStatsService {

    private final UserRepository userRepository;
    private final ConnectionRepository connectionRepository;
    private final MentorshipRequestRepository mentorshipRequestRepository;
    private final JobRepository jobRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final EventRepository eventRepository;
    private final PostRepository postRepository;
    private final AlumniProfileRepository alumniProfileRepository;
    private final ReportRepository reportRepository;

    @Transactional(readOnly = true)
    public DashboardStats dashboardStats() {
        LocalDateTime weekAgo = LocalDateTime.now().minusDays(7);
        return new DashboardStats(
                userRepository.countByRole(Role.STUDENT),
                userRepository.countByRole(Role.ALUMNI),
                userRepository.countByAccountStatus(AccountStatus.ACTIVE),
                userRepository.countByAccountStatus(AccountStatus.INACTIVE),
                connectionRepository.countByStatus(ConnectionStatus.ACCEPTED),
                connectionRepository.countByStatus(ConnectionStatus.PENDING),
                mentorshipRequestRepository.count(),
                mentorshipRequestRepository.countByStatus(RequestStatus.PENDING),
                jobRepository.count(),
                jobRepository.countByActiveTrueAndApplicationDeadlineAfter(LocalDate.now()),
                eventRepository.count(),
                eventRepository.countByEventDateAfter(LocalDateTime.now()),
                postRepository.count(),
                jobApplicationRepository.count(),
                alumniProfileRepository.countByVerificationStatus(VerificationStatus.PENDING),
                reportRepository.countByStatus(ReportStatus.OPEN),
                userRepository.countByCreatedAtAfter(weekAgo)
        );
    }
}
