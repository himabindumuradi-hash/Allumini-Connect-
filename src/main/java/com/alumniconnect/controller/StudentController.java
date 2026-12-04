package com.alumniconnect.controller;

import com.alumniconnect.dto.JobForm;
import com.alumniconnect.dto.MentorshipRequestForm;
import com.alumniconnect.entity.*;
import com.alumniconnect.entity.enums.ConnectionStatus;
import com.alumniconnect.entity.enums.RequestStatus;
import com.alumniconnect.entity.enums.Role;
import com.alumniconnect.repository.ConnectionRepository;
import com.alumniconnect.security.UserPrincipal;
import com.alumniconnect.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequiredArgsConstructor
public class StudentController {

    private final UserService userService;
    private final ConnectionService connectionService;
    private final MentorshipService mentorshipService;
    private final PostService postService;
    private final EventService eventService;
    private final JobService jobService;
    private final DirectoryService directoryService;

    @GetMapping("/student/dashboard")
    public String dashboard(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        User student = userService.getById(principal.getId());
        if (student.getRole() != Role.STUDENT) {
            return "redirect:" + principal.getDashboardUrl();
        }

        List<AlumniProfile> suggested = directoryService.featuredAlumni(6);
        Map<Long, String> connectionStatuses = new HashMap<>();
        for (AlumniProfile profile : suggested) {
            connectionStatuses.put(profile.getUser().getId(),
                    connectionService.statusBetween(student.getId(), profile.getUser().getId()));
        }

        model.addAttribute("student", student);
        model.addAttribute("completion", userService.profileCompletion(student));
        model.addAttribute("connectionCount", connectionService.acceptedCount(student.getId()));
        model.addAttribute("pendingCount", connectionService.pendingCount(student.getId()));
        model.addAttribute("mentorMatches", mentorshipService.recommendMentors(student, 3));
        model.addAttribute("mentorshipRequests", mentorshipService.studentRequests(student.getId()));
        model.addAttribute("recentPosts", postService.feed(null).stream().limit(5).toList());
        model.addAttribute("upcomingEvents", eventService.upcomingEvents(3));
        model.addAttribute("latestJobs", jobService.latestJobs(4));
        model.addAttribute("suggestedAlumni", suggested);
        model.addAttribute("connectionStatuses", connectionStatuses);
        model.addAttribute("applications", jobService.applicationsForStudent(student.getId()).stream().limit(4).toList());
        model.addAttribute("applicationCount", jobService.applicationsCountForStudent(student.getId()));
        model.addAttribute("mentorshipForm", new MentorshipRequestForm());
        model.addAttribute("myEventRegistrations", eventService.myRegistrations(student.getId()).stream()
                .filter(r -> r.getStatus() == com.alumniconnect.entity.enums.RegistrationStatus.REGISTERED)
                .filter(r -> !r.getEvent().isPast())
                .limit(3).toList());
        return "student/dashboard";
    }

    @GetMapping("/student/profile")
    public String profile(@AuthenticationPrincipal UserPrincipal principal) {
        return "redirect:/profile/" + principal.getId();
    }
}
