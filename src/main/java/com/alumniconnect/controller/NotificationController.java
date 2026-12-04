package com.alumniconnect.controller;

import com.alumniconnect.security.UserPrincipal;
import com.alumniconnect.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping("/notifications")
    public String notifications(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        model.addAttribute("notifications", notificationService.forUser(principal.getId()));
        return "notifications/list";
    }

    @PostMapping("/notifications/read-all")
    public String markAllRead(@AuthenticationPrincipal UserPrincipal principal,
                              RedirectAttributes redirectAttributes) {
        notificationService.markAllRead(principal.getId());
        redirectAttributes.addFlashAttribute("success", "All notifications marked as read.");
        return "redirect:/notifications";
    }

    @PostMapping("/notifications/{id}/read")
    public String markRead(@PathVariable Long id,
                           @AuthenticationPrincipal UserPrincipal principal,
                           RedirectAttributes redirectAttributes) {
        notificationService.markRead(id, principal.getId());
        return "redirect:/notifications";
    }
}
