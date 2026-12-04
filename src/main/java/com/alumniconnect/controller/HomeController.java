package com.alumniconnect.controller;

import com.alumniconnect.entity.User;
import com.alumniconnect.security.UserPrincipal;
import com.alumniconnect.service.AdminStatsService;
import com.alumniconnect.service.DirectoryService;
import com.alumniconnect.service.EventService;
import com.alumniconnect.service.JobService;
import com.alumniconnect.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private final AdminStatsService adminStatsService;
    private final DirectoryService directoryService;
    private final EventService eventService;
    private final JobService jobService;
    private final UserService userService;

    @GetMapping("/")
    public String landing(Model model, @AuthenticationPrincipal UserPrincipal principal) {
        if (principal != null) {
            return "redirect:" + principal.getDashboardUrl();
        }
        model.addAttribute("stats", adminStatsService.dashboardStats());
        model.addAttribute("featuredAlumni", directoryService.featuredAlumni(6));
        model.addAttribute("upcomingEvents", eventService.upcomingEvents(3));
        model.addAttribute("latestJobs", jobService.latestJobs(3));
        model.addAttribute("alumniCount", userService.countAll());
        return "index";
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal UserPrincipal principal) {
        return "redirect:" + principal.getDashboardUrl();
    }

    @GetMapping("/403")
    public String forbidden() {
        return "error/403";
    }
}
