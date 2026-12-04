package com.alumniconnect.service;

import com.alumniconnect.entity.EngagementLog;
import com.alumniconnect.entity.User;
import com.alumniconnect.repository.EngagementLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EngagementService {

    private final EngagementLogRepository engagementLogRepository;

    @Transactional
    public void log(User user, String type, String description) {
        EngagementLog entry = EngagementLog.builder()
                .user(user)
                .activityType(type)
                .activityDescription(description)
                .build();
        engagementLogRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public List<EngagementLog> recentGlobal() {
        return engagementLogRepository.findTop25ByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<EngagementLog> recentForUser(Long userId) {
        return engagementLogRepository.findRecentForUser(userId).stream().limit(12).toList();
    }

    @Transactional(readOnly = true)
    public long activitiesThisWeek() {
        return engagementLogRepository.countByCreatedAtAfter(LocalDateTime.now().minusDays(7));
    }

    @Transactional(readOnly = true)
    public List<Object[]> activityBreakdown() {
        return engagementLogRepository.countByActivityType();
    }
}
