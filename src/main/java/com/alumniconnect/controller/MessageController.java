package com.alumniconnect.controller;

import com.alumniconnect.dto.ConversationSummary;
import com.alumniconnect.dto.MessageForm;
import com.alumniconnect.entity.Message;
import com.alumniconnect.entity.User;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.security.UserPrincipal;
import com.alumniconnect.service.MessageService;
import com.alumniconnect.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;
    private final UserService userService;

    @GetMapping("/messages")
    public String inbox(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        User current = userService.getById(principal.getId());
        List<ConversationSummary> conversations = messageService.conversations(current.getId());
        model.addAttribute("conversations", conversations);
        model.addAttribute("selectedUser", null);
        model.addAttribute("messages", List.of());
        model.addAttribute("messageForm", new MessageForm());
        return "messages/inbox";
    }

    @GetMapping("/messages/{userId}")
    public String conversation(@PathVariable Long userId,
                               @AuthenticationPrincipal UserPrincipal principal,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        User current = userService.getById(principal.getId());
        User other = userService.getById(userId);
        try {
            List<Message> messages = messageService.openConversation(current.getId(), userId);
            model.addAttribute("conversations", messageService.conversations(current.getId()));
            model.addAttribute("selectedUser", other);
            model.addAttribute("messages", messages);
            model.addAttribute("messageForm", new MessageForm());
            model.addAttribute("currentUserId", current.getId());
            return "messages/inbox";
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/messages";
        }
    }

    @PostMapping("/messages/{userId}")
    public String send(@PathVariable Long userId,
                       @Valid @ModelAttribute("messageForm") MessageForm messageForm,
                       BindingResult bindingResult,
                       @AuthenticationPrincipal UserPrincipal principal,
                       RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", bindingResult.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/messages/" + userId;
        }
        try {
            messageService.send(userService.getById(principal.getId()), userId, messageForm.getContent());
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/messages/" + userId;
    }
}
