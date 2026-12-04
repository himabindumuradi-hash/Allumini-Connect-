package com.alumniconnect.controller;

import com.alumniconnect.dto.EventForm;
import com.alumniconnect.entity.*;
import com.alumniconnect.entity.enums.*;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.security.UserPrincipal;
import com.alumniconnect.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class AdminController {

    private final AdminStatsService adminStatsService;
    private final UserService userService;
    private final EventService eventService;
    private final JobService jobService;
    private final PostService postService;
    private final ModerationService moderationService;
    private final EngagementService engagementService;
    private final com.alumniconnect.repository.AlumniProfileRepository alumniProfileRepository;
    private final com.alumniconnect.repository.JobRepository jobRepository;

    @GetMapping("/admin/dashboard")
    public String dashboard(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        model.addAttribute("stats", adminStatsService.dashboardStats());
        model.addAttribute("recentActivity", engagementService.recentGlobal());
        model.addAttribute("pendingAlumni", alumniProfileRepository
                .findByVerificationStatusOrderByUserFullNameAsc(VerificationStatus.PENDING)
                .stream().limit(5).toList());
        model.addAttribute("openReports", moderationService.openReports().stream().limit(5).toList());
        model.addAttribute("recentUsers", userService.allUsers().stream().limit(6).toList());
        model.addAttribute("activityBreakdown", engagementService.activityBreakdown());
        return "admin/dashboard";
    }

    @GetMapping("/admin/users")
    public String users(@RequestParam(required = false) String keyword,
                        @RequestParam(required = false) Role role,
                        @RequestParam(required = false) AccountStatus status,
                        Model model) {
        model.addAttribute("users", userService.searchUsers(keyword, role, status));
        model.addAttribute("roles", Role.values());
        model.addAttribute("statuses", AccountStatus.values());
        model.addAttribute("keyword", keyword);
        model.addAttribute("roleFilter", role);
        model.addAttribute("statusFilter", status);
        return "admin/users";
    }

    @PostMapping("/admin/users/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam AccountStatus status,
                               @AuthenticationPrincipal UserPrincipal principal,
                               RedirectAttributes redirectAttributes) {
        try {
            userService.setAccountStatus(id, status, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Account status updated.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/admin/users/{id}/verify")
    public String verify(@PathVariable Long id,
                         @RequestParam VerificationStatus status,
                         @AuthenticationPrincipal UserPrincipal principal,
                         RedirectAttributes redirectAttributes) {
        try {
            userService.setVerificationStatus(id, status, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Alumni verification status updated.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    // ------------------------------------------------------------------
    // Event management
    // ------------------------------------------------------------------

    @GetMapping("/admin/events")
    public String events(Model model) {
        model.addAttribute("events", eventService.allEvents());
        return "admin/events";
    }

    @GetMapping("/admin/events/new")
    public String newEvent(Model model) {
        model.addAttribute("eventForm", new EventForm());
        model.addAttribute("adminMode", true);
        return "events/form";
    }

    @PostMapping("/admin/events")
    public String createEvent(@Valid @ModelAttribute("eventForm") EventForm eventForm,
                              BindingResult bindingResult,
                              @AuthenticationPrincipal UserPrincipal principal,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("adminMode", true);
            return "events/form";
        }
        try {
            eventService.createEvent(eventForm, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Event created.");
            return "redirect:/admin/events";
        } catch (BusinessException ex) {
            model.addAttribute("adminMode", true);
            model.addAttribute("error", ex.getMessage());
            return "events/form";
        }
    }

    @GetMapping("/admin/events/{id}/edit")
    public String editEvent(@PathVariable Long id, Model model) {
        Event event = eventService.getEvent(id);
        EventForm form = new EventForm();
        form.setTitle(event.getTitle());
        form.setDescription(event.getDescription());
        form.setEventDate(event.getEventDate());
        form.setEndDate(event.getEndDate());
        form.setLocation(event.getLocation());
        form.setCategory(event.getCategory());
        form.setCapacity(event.getCapacity());
        model.addAttribute("eventForm", form);
        model.addAttribute("event", event);
        model.addAttribute("adminMode", true);
        return "events/form";
    }

    @PostMapping("/admin/events/{id}")
    public String updateEvent(@PathVariable Long id,
                              @Valid @ModelAttribute("eventForm") EventForm eventForm,
                              BindingResult bindingResult,
                              @AuthenticationPrincipal UserPrincipal principal,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("adminMode", true);
            model.addAttribute("event", eventService.getEvent(id));
            return "events/form";
        }
        try {
            eventService.updateEvent(id, eventForm, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Event updated.");
            return "redirect:/admin/events";
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/admin/events/" + id + "/edit";
        }
    }

    @PostMapping("/admin/events/{id}/delete")
    public String deleteEvent(@PathVariable Long id,
                              @AuthenticationPrincipal UserPrincipal principal,
                              RedirectAttributes redirectAttributes) {
        try {
            eventService.deleteEvent(id, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Event deleted.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/events";
    }

    @GetMapping("/admin/events/{id}/registrations")
    public String eventRegistrations(@PathVariable Long id,
                                     @AuthenticationPrincipal UserPrincipal principal,
                                     Model model,
                                     RedirectAttributes redirectAttributes) {
        try {
            model.addAttribute("event", eventService.getEvent(id));
            model.addAttribute("registrations", eventService.registrations(id, userService.getById(principal.getId())));
            return "admin/event-registrations";
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/admin/events";
        }
    }

    // ------------------------------------------------------------------
    // Job moderation
    // ------------------------------------------------------------------

    @GetMapping("/admin/jobs")
    public String jobs(Model model) {
        model.addAttribute("jobs", jobRepository.findAllByOrderByCreatedAtDesc());
        return "admin/jobs";
    }

    @PostMapping("/admin/jobs/{id}/toggle")
    public String toggleJob(@PathVariable Long id,
                            @AuthenticationPrincipal UserPrincipal principal,
                            RedirectAttributes redirectAttributes) {
        try {
            jobService.toggleActive(id, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Job status updated.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/jobs";
    }

    @PostMapping("/admin/jobs/{id}/delete")
    public String deleteJob(@PathVariable Long id,
                            @AuthenticationPrincipal UserPrincipal principal,
                            RedirectAttributes redirectAttributes) {
        try {
            jobService.deleteJob(id, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Job posting deleted.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/jobs";
    }

    // ------------------------------------------------------------------
    // Content moderation
    // ------------------------------------------------------------------

    @GetMapping("/admin/posts")
    public String posts(@RequestParam(required = false) String keyword, Model model) {
        model.addAttribute("posts", postService.feed(keyword));
        model.addAttribute("keyword", keyword);
        return "admin/posts";
    }

    @PostMapping("/admin/posts/{id}/delete")
    public String deletePost(@PathVariable Long id,
                             @AuthenticationPrincipal UserPrincipal principal,
                             RedirectAttributes redirectAttributes) {
        try {
            postService.deletePost(id, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Post removed from the forum.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/posts";
    }

    @PostMapping("/admin/comments/{id}/delete")
    public String deleteComment(@PathVariable Long id,
                                @RequestParam(defaultValue = "0") Long postId,
                                @AuthenticationPrincipal UserPrincipal principal,
                                RedirectAttributes redirectAttributes) {
        try {
            postService.deleteComment(id, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Comment removed.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/posts#post-" + postId;
    }

    @GetMapping("/admin/reports")
    public String reports(@RequestParam(required = false) String filter, Model model) {
        if ("open".equals(filter)) {
            model.addAttribute("reports", moderationService.openReports());
        } else {
            model.addAttribute("reports", moderationService.allReports());
        }
        model.addAttribute("filter", filter);
        model.addAttribute("openCount", moderationService.openReportCount());
        return "admin/reports";
    }

    @PostMapping("/admin/reports/{id}/resolve")
    public String resolveReport(@PathVariable Long id,
                                @AuthenticationPrincipal UserPrincipal principal,
                                RedirectAttributes redirectAttributes) {
        try {
            moderationService.resolve(id, userService.getById(principal.getId()), true);
            redirectAttributes.addFlashAttribute("success", "Report resolved.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/reports";
    }

    @PostMapping("/admin/reports/{id}/dismiss")
    public String dismissReport(@PathVariable Long id,
                                @AuthenticationPrincipal UserPrincipal principal,
                                RedirectAttributes redirectAttributes) {
        try {
            moderationService.resolve(id, userService.getById(principal.getId()), false);
            redirectAttributes.addFlashAttribute("success", "Report dismissed.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/reports";
    }

    @GetMapping("/admin/activity")
    public String activity(Model model) {
        model.addAttribute("activity", engagementService.recentGlobal());
        model.addAttribute("breakdown", engagementService.activityBreakdown());
        model.addAttribute("weeklyCount", engagementService.activitiesThisWeek());
        return "admin/activity";
    }
}
