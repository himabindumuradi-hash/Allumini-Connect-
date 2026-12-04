package com.alumniconnect.controller;

import com.alumniconnect.entity.*;
import com.alumniconnect.entity.enums.ApplicationStatus;
import com.alumniconnect.entity.enums.RequestStatus;
import com.alumniconnect.entity.enums.Role;
import com.alumniconnect.repository.JobApplicationRepository;
import com.alumniconnect.security.UserPrincipal;
import com.alumniconnect.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class AlumniController {

    private final UserService userService;
    private final ConnectionService connectionService;
    private final MentorshipService mentorshipService;
    private final EventService eventService;
    private final JobService jobService;
    private final EngagementService engagementService;
    private final JobApplicationRepository jobApplicationRepository;

    @GetMapping("/alumni/dashboard")
    public String dashboard(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        User alumni = userService.getById(principal.getId());
        if (alumni.getRole() != Role.ALUMNI) {
            return "redirect:" + principal.getDashboardUrl();
        }

        List<MentorshipRequest> mentorshipRequests = mentorshipService.alumniRequests(alumni.getId());
        List<Job> myJobs = jobService.jobsByAlumni(alumni.getId());
        List<JobApplication> recentApplications = jobApplicationRepository
                .findTop5ByJobAlumniIdOrderByAppliedAtDesc(alumni.getId());

        model.addAttribute("alumni", alumni);
        model.addAttribute("profile", alumni.getAlumniProfile());
        model.addAttribute("completion", userService.profileCompletion(alumni));
        model.addAttribute("connectionCount", connectionService.acceptedCount(alumni.getId()));
        model.addAttribute("pendingConnections", connectionService.pendingReceived(alumni.getId()));
        model.addAttribute("pendingMentorship", mentorshipRequests.stream()
                .filter(r -> r.getStatus() == RequestStatus.PENDING).toList());
        model.addAttribute("acceptedMentorship", mentorshipRequests.stream()
                .filter(r -> r.getStatus() == RequestStatus.ACCEPTED).toList());
        model.addAttribute("mentorshipRequests", mentorshipRequests.stream().limit(5).toList());
        model.addAttribute("upcomingEvents", eventService.upcomingEvents(3));
        model.addAttribute("myJobs", myJobs.stream().limit(4).toList());
        model.addAttribute("jobCount", myJobs.size());
        model.addAttribute("applicationCount", jobService.applicationsCountForAlumni(alumni.getId()));
        model.addAttribute("recentApplications", recentApplications);
        model.addAttribute("activity", engagementService.recentForUser(alumni.getId()));
        model.addAttribute("shortlistedCount", jobApplicationRepository.countForAlumniByStatus(alumni.getId(), ApplicationStatus.SHORTLISTED));
        return "alumni/dashboard";
    }

    @GetMapping("/alumni/profile")
    public String profile(@AuthenticationPrincipal UserPrincipal principal) {
        return "redirect:/profile/edit/alumni";
    }
}
