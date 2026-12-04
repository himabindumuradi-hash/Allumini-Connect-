package com.alumniconnect.controller;

import com.alumniconnect.entity.Connection;
import com.alumniconnect.entity.User;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.security.UserPrincipal;
import com.alumniconnect.service.ConnectionService;
import com.alumniconnect.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.net.URI;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class ConnectionController {

    private final ConnectionService connectionService;
    private final UserService userService;

    @GetMapping("/connections")
    public String connections(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        User current = userService.getById(principal.getId());
        model.addAttribute("received", connectionService.pendingReceived(current.getId()));
        model.addAttribute("sent", connectionService.pendingSent(current.getId()));
        model.addAttribute("accepted", connectionService.accepted(current.getId()));
        model.addAttribute("currentUserId", current.getId());
        model.addAttribute("acceptedCount", connectionService.acceptedCount(current.getId()));
        return "connections/list";
    }

    @PostMapping("/connections/request/{userId}")
    public String sendRequest(@PathVariable Long userId,
                              @AuthenticationPrincipal UserPrincipal principal,
                              HttpServletRequest request,
                              RedirectAttributes redirectAttributes) {
        try {
            User sender = userService.getById(principal.getId());
            connectionService.sendRequest(sender, userId);
            redirectAttributes.addFlashAttribute("success", "Connection request sent.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectBack(request, "/directory");
    }

    @PostMapping("/connections/{id}/accept")
    public String accept(@PathVariable Long id,
                         @AuthenticationPrincipal UserPrincipal principal,
                         HttpServletRequest request,
                         RedirectAttributes redirectAttributes) {
        try {
            connectionService.accept(id, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Connection accepted. You can now send messages.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectBack(request, "/connections");
    }

    @PostMapping("/connections/{id}/reject")
    public String reject(@PathVariable Long id,
                         @AuthenticationPrincipal UserPrincipal principal,
                         HttpServletRequest request,
                         RedirectAttributes redirectAttributes) {
        try {
            connectionService.reject(id, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Connection request declined.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectBack(request, "/connections");
    }

    @PostMapping("/connections/{id}/remove")
    public String remove(@PathVariable Long id,
                         @AuthenticationPrincipal UserPrincipal principal,
                         HttpServletRequest request,
                         RedirectAttributes redirectAttributes) {
        try {
            connectionService.remove(id, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Connection removed.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectBack(request, "/connections");
    }

    private String redirectBack(HttpServletRequest request, String fallback) {
        String referer = request.getHeader("Referer");
        if (referer != null) {
            try {
                String path = URI.create(referer).getPath();
                if (path != null && path.startsWith("/") && !path.startsWith("//")) {
                    return "redirect:" + path;
                }
            } catch (IllegalArgumentException ignored) {
                // fall through to the default target
            }
        }
        return "redirect:" + fallback;
    }
}
