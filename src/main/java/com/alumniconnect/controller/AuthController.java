package com.alumniconnect.controller;

import com.alumniconnect.dto.ForgotPasswordForm;
import com.alumniconnect.dto.RegisterForm;
import com.alumniconnect.dto.ResetPasswordForm;
import com.alumniconnect.entity.User;
import com.alumniconnect.entity.enums.Role;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.security.UserPrincipal;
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
import java.util.Optional;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @GetMapping("/login")
    public String login(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        if (principal != null) {
            return "redirect:" + principal.getDashboardUrl();
        }
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        if (principal != null) {
            return "redirect:" + principal.getDashboardUrl();
        }
        if (!model.containsAttribute("registerForm")) {
            model.addAttribute("registerForm", new RegisterForm());
        }
        model.addAttribute("roles", List.of(Role.STUDENT, Role.ALUMNI));
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registerForm") RegisterForm form,
                           BindingResult bindingResult,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        if (!form.getPassword().equals(form.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", "Passwords do not match");
        }
        if (form.getRole() == Role.STUDENT && (form.getEnrollmentNumber() == null || form.getEnrollmentNumber().isBlank())) {
            bindingResult.rejectValue("enrollmentNumber", "enrollment.required", "Enrollment number is required for students");
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("roles", List.of(Role.STUDENT, Role.ALUMNI));
            return "auth/register";
        }
        try {
            User user = userService.register(form);
            redirectAttributes.addFlashAttribute("success",
                    "Welcome to AlumniConnect, " + user.getFullName() + "! Your account is ready — please sign in.");
            redirectAttributes.addFlashAttribute("registeredEmail", user.getEmail());
            return "redirect:/login?registered";
        } catch (BusinessException ex) {
            model.addAttribute("roles", List.of(Role.STUDENT, Role.ALUMNI));
            model.addAttribute("error", ex.getMessage());
            return "auth/register";
        }
    }

    @GetMapping("/forgot-password")
    public String forgotPasswordPage(Model model) {
        if (!model.containsAttribute("forgotPasswordForm")) {
            model.addAttribute("forgotPasswordForm", new ForgotPasswordForm());
        }
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String forgotPassword(@Valid @ModelAttribute("forgotPasswordForm") ForgotPasswordForm form,
                                 BindingResult bindingResult,
                                 Model model) {
        if (bindingResult.hasErrors()) {
            return "auth/forgot-password";
        }
        Optional<String> token = userService.createPasswordResetToken(form.getEmail());
        model.addAttribute("message",
                "If an account exists for that email address, a password reset link has been generated.");
        if (token.isPresent() && userService.isResetLinkExposed()) {
            model.addAttribute("devResetLink", "/reset-password?token=" + token.get());
        }
        return "auth/forgot-password";
    }

    @GetMapping("/reset-password")
    public String resetPasswordPage(@RequestParam(required = false) String token, Model model) {
        ResetPasswordForm form = new ResetPasswordForm();
        form.setToken(token);
        model.addAttribute("resetPasswordForm", form);
        if (token == null || token.isBlank()) {
            model.addAttribute("error", "This reset link is missing its token.");
        }
        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    public String resetPassword(@Valid @ModelAttribute("resetPasswordForm") ResetPasswordForm form,
                                BindingResult bindingResult,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        if (!form.getNewPassword().equals(form.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", "Passwords do not match");
        }
        if (bindingResult.hasErrors()) {
            return "auth/reset-password";
        }
        try {
            userService.resetPassword(form.getToken(), form.getNewPassword(), form.getConfirmPassword());
            redirectAttributes.addFlashAttribute("success", "Your password has been reset. Please sign in with your new password.");
            return "redirect:/login?reset";
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            return "auth/reset-password";
        }
    }
}
