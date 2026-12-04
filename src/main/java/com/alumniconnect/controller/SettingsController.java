package com.alumniconnect.controller;

import com.alumniconnect.dto.PasswordChangeForm;
import com.alumniconnect.entity.User;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.security.UserPrincipal;
import com.alumniconnect.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class SettingsController {

    private final UserService userService;

    @GetMapping("/settings")
    public String settings(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        User current = userService.getById(principal.getId());
        model.addAttribute("currentUser", current);
        model.addAttribute("passwordChangeForm", new PasswordChangeForm());
        model.addAttribute("completion", userService.profileCompletion(current));
        return "settings/index";
    }

    @PostMapping("/settings/password")
    public String changePassword(@Valid @ModelAttribute("passwordChangeForm") PasswordChangeForm form,
                                 BindingResult bindingResult,
                                 @AuthenticationPrincipal UserPrincipal principal,
                                 RedirectAttributes redirectAttributes) {
        if (!form.getNewPassword().equals(form.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", "Passwords do not match");
        }
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", bindingResult.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/settings";
        }
        try {
            userService.changePassword(userService.getById(principal.getId()),
                    form.getCurrentPassword(), form.getNewPassword(), form.getConfirmPassword());
            redirectAttributes.addFlashAttribute("success", "Your password has been changed.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/settings";
    }
}
