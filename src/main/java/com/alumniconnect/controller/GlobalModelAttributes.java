package com.alumniconnect.controller;

import com.alumniconnect.entity.User;
import com.alumniconnect.security.UserPrincipal;
import com.alumniconnect.service.ConnectionService;
import com.alumniconnect.service.MessageService;
import com.alumniconnect.service.NotificationService;
import com.alumniconnect.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.time.Year;

@ControllerAdvice
@RequiredArgsConstructor
public class GlobalModelAttributes {

    private final UserService userService;
    private final NotificationService notificationService;
    private final MessageService messageService;
    private final ConnectionService connectionService;

    @ModelAttribute
    public void addCommonAttributes(Model model, @AuthenticationPrincipal UserPrincipal principal,
                                    HttpServletRequest request) {
        model.addAttribute("appName", "AlumniConnect");
        model.addAttribute("currentYear", Year.now().getValue());
        model.addAttribute("currentPath", request.getRequestURI());
        if (principal == null) {
            return;
        }
        try {
            User user = userService.getById(principal.getId());
            model.addAttribute("currentUser", user);
            model.addAttribute("navNotifications", notificationService.latestForUser(user.getId()));
            model.addAttribute("unreadNotificationCount", notificationService.unreadCount(user.getId()));
            model.addAttribute("unreadMessageCount", messageService.unreadCount(user.getId()));
            model.addAttribute("pendingConnectionCount", connectionService.pendingCount(user.getId()));
            model.addAttribute("profileCompletion", userService.profileCompletion(user));
        } catch (Exception ignored) {
            // The account may have been removed while a session was still active.
        }
    }
}
