package com.alumniconnect.controller;

import com.alumniconnect.dto.MentorshipRequestForm;
import com.alumniconnect.entity.User;
import com.alumniconnect.entity.enums.RequestStatus;
import com.alumniconnect.entity.enums.Role;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.security.UserPrincipal;
import com.alumniconnect.service.MentorshipService;
import com.alumniconnect.service.UserService;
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
public class MentorshipController {

    private final MentorshipService mentorshipService;
    private final UserService userService;

    @GetMapping("/mentorship")
    public String mentorship(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        User current = userService.getById(principal.getId());
        model.addAttribute("currentUser", current);

        if (current.getRole() == Role.STUDENT) {
            model.addAttribute("mentorMatches", mentorshipService.recommendMentors(current, 12));
            model.addAttribute("requests", mentorshipService.studentRequests(current.getId()));
            model.addAttribute("activeMentorships", mentorshipService.activeForStudent(current.getId()));
            model.addAttribute("mentorshipForm", new MentorshipRequestForm());
        } else if (current.getRole() == Role.ALUMNI) {
            model.addAttribute("requests", mentorshipService.alumniRequests(current.getId()));
            model.addAttribute("pendingCount", mentorshipService.pendingForAlumni(current.getId()));
        } else {
            return "redirect:/admin/dashboard";
        }
        return "mentorship/index";
    }

    @PostMapping("/mentorship/request/{alumniId}")
    public String requestMentorship(@PathVariable Long alumniId,
                                    @Valid @ModelAttribute MentorshipRequestForm mentorshipForm,
                                    BindingResult bindingResult,
                                    @AuthenticationPrincipal UserPrincipal principal,
                                    RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", bindingResult.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/mentorship";
        }
        try {
            mentorshipService.sendRequest(userService.getById(principal.getId()), alumniId, mentorshipForm.getMessage());
            redirectAttributes.addFlashAttribute("success", "Mentorship request sent. You will be notified when the mentor responds.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/mentorship";
    }

    @PostMapping("/mentorship/{id}/accept")
    public String accept(@PathVariable Long id,
                         @AuthenticationPrincipal UserPrincipal principal,
                         RedirectAttributes redirectAttributes) {
        try {
            mentorshipService.respond(id, userService.getById(principal.getId()), true);
            redirectAttributes.addFlashAttribute("success", "Mentorship request accepted.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/mentorship";
    }

    @PostMapping("/mentorship/{id}/reject")
    public String reject(@PathVariable Long id,
                         @AuthenticationPrincipal UserPrincipal principal,
                         RedirectAttributes redirectAttributes) {
        try {
            mentorshipService.respond(id, userService.getById(principal.getId()), false);
            redirectAttributes.addFlashAttribute("success", "Mentorship request declined.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/mentorship";
    }

    @PostMapping("/mentorship/{id}/complete")
    public String complete(@PathVariable Long id,
                           @AuthenticationPrincipal UserPrincipal principal,
                           RedirectAttributes redirectAttributes) {
        try {
            mentorshipService.complete(id, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Mentorship marked as completed.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/mentorship";
    }
}
