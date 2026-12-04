package com.alumniconnect.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class DashboardStats {

    private final long totalStudents;
    private final long totalAlumni;
    private final long activeUsers;
    private final long inactiveUsers;
    private final long totalConnections;
    private final long pendingConnections;
    private final long totalMentorshipRequests;
    private final long pendingMentorshipRequests;
    private final long totalJobs;
    private final long openJobs;
    private final long totalEvents;
    private final long upcomingEvents;
    private final long totalPosts;
    private final long totalApplications;
    private final long pendingVerifications;
    private final long openReports;
    private final long newUsersThisWeek;
}
