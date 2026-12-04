package com.alumniconnect.controller;

import com.alumniconnect.dto.*;
import com.alumniconnect.entity.*;
import com.alumniconnect.entity.enums.Role;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.exception.ResourceNotFoundException;
import com.alumniconnect.security.UserPrincipal;
import com.alumniconnect.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class ProfileController {

    private final UserService userService;
    private final ProfileService profileService;
    private final ConnectionService connectionService;
    private final MentorshipService mentorshipService;
    private final PostService postService;
    private final JobService jobService;

    @GetMapping("/profile/{id}")
    public String viewProfile(@PathVariable Long id,
                              @AuthenticationPrincipal UserPrincipal principal,
                              Model model) {
        User viewer = userService.getById(principal.getId());
        User profileUser = userService.getById(id);

        if (profileUser.getRole() == Role.ADMIN && !viewer.getId().equals(id)) {
            throw new ResourceNotFoundException("Profile not found.");
        }

        boolean self = viewer.getId().equals(id);
        boolean admin = viewer.getRole() == Role.ADMIN;
        boolean connected = !self && connectionService.connected(viewer.getId(), id);

        model.addAttribute("profileUser", profileUser);
        model.addAttribute("self", self);
        model.addAttribute("canViewContact", self || admin || connected);
        model.addAttribute("connected", connected);
        model.addAttribute("connectionStatus", self ? "SELF" : connectionService.statusBetween(viewer.getId(), id));
        model.addAttribute("userPosts", postService.postsByUser(id).stream().limit(5).toList());
        model.addAttribute("postCount", postService.postsByUser(id).size());

        if (profileUser.getRole() == Role.STUDENT) {
            model.addAttribute("studentProfile", profileUser.getStudentProfile());
        } else if (profileUser.getRole() == Role.ALUMNI) {
            model.addAttribute("alumniProfile", profileUser.getAlumniProfile());
            model.addAttribute("mentorshipStatus", viewer.getRole() == Role.STUDENT
                    ? mentorshipService.latestStatus(viewer.getId(), id) : "NONE");
            model.addAttribute("openJobs", jobService.jobsByAlumni(id).stream()
                    .filter(Job::isOpen).toList());
        }

        if (self) {
            model.addAttribute("completion", userService.profileCompletion(profileUser));
        }
        return "profile/view";
    }

    @GetMapping("/profile/edit")
    public String editRedirect(@AuthenticationPrincipal UserPrincipal principal) {
        return "redirect:" + (principal.getRole() == Role.ALUMNI ? "/profile/edit/alumni" : "/profile/edit/student");
    }

    @GetMapping("/profile/edit/student")
    public String editStudentProfile(@AuthenticationPrincipal UserPrincipal principal,
                                     Model model,
                                     RedirectAttributes redirectAttributes) {
        User user = userService.getById(principal.getId());
        if (user.getRole() != Role.STUDENT) {
            redirectAttributes.addFlashAttribute("error", "Only students can edit a student profile.");
            return "redirect:" + principal.getDashboardUrl();
        }
        StudentProfile profile = profileService.getStudentProfile(user.getId());
        model.addAttribute("profile", profile);
        model.addAttribute("studentProfileForm", toStudentForm(profile));
        model.addAttribute("completion", userService.profileCompletion(user));
        return "profile/edit-student";
    }

    @PostMapping("/profile/edit/student")
    public String updateStudentProfile(@Valid @ModelAttribute("studentProfileForm") StudentProfileForm form,
                                       BindingResult bindingResult,
                                       @AuthenticationPrincipal UserPrincipal principal,
                                       Model model,
                                       RedirectAttributes redirectAttributes) {
        User user = userService.getById(principal.getId());
        if (bindingResult.hasErrors()) {
            model.addAttribute("profile", profileService.getStudentProfile(user.getId()));
            model.addAttribute("completion", userService.profileCompletion(user));
            return "profile/edit-student";
        }
        try {
            profileService.updateStudentProfile(user, form);
            redirectAttributes.addFlashAttribute("success", "Your profile has been updated.");
            return "redirect:/profile/" + user.getId();
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/profile/edit/student";
        }
    }

    @GetMapping("/profile/edit/alumni")
    public String editAlumniProfile(@AuthenticationPrincipal UserPrincipal principal,
                                    Model model,
                                    RedirectAttributes redirectAttributes) {
        User user = userService.getById(principal.getId());
        if (user.getRole() != Role.ALUMNI) {
            redirectAttributes.addFlashAttribute("error", "Only alumni can edit an alumni profile.");
            return "redirect:" + principal.getDashboardUrl();
        }
        AlumniProfile profile = profileService.getAlumniProfile(user.getId());
        model.addAttribute("profile", profile);
        model.addAttribute("alumniProfileForm", toAlumniForm(profile));
        model.addAttribute("experienceForm", new ExperienceForm());
        model.addAttribute("educationForm", new EducationForm());
        model.addAttribute("completion", userService.profileCompletion(user));
        return "profile/edit-alumni";
    }

    @PostMapping("/profile/edit/alumni")
    public String updateAlumniProfile(@Valid @ModelAttribute("alumniProfileForm") AlumniProfileForm form,
                                      BindingResult bindingResult,
                                      @AuthenticationPrincipal UserPrincipal principal,
                                      Model model,
                                      RedirectAttributes redirectAttributes) {
        User user = userService.getById(principal.getId());
        if (bindingResult.hasErrors()) {
            model.addAttribute("profile", profileService.getAlumniProfile(user.getId()));
            model.addAttribute("experienceForm", new ExperienceForm());
            model.addAttribute("educationForm", new EducationForm());
            model.addAttribute("completion", userService.profileCompletion(user));
            return "profile/edit-alumni";
        }
        try {
            profileService.updateAlumniProfile(user, form);
            redirectAttributes.addFlashAttribute("success", "Your professional profile has been updated.");
            return "redirect:/profile/" + user.getId();
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/profile/edit/alumni";
        }
    }

    @PostMapping("/profile/photo")
    public String updatePhoto(@RequestParam("photo") MultipartFile photo,
                              @AuthenticationPrincipal UserPrincipal principal,
                              RedirectAttributes redirectAttributes) {
        try {
            profileService.updatePhoto(userService.getById(principal.getId()), photo);
            redirectAttributes.addFlashAttribute("success", "Profile photo updated.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/profile/edit";
    }

    @PostMapping("/profile/experience")
    public String addExperience(@Valid @ModelAttribute ExperienceForm experienceForm,
                                BindingResult bindingResult,
                                @AuthenticationPrincipal UserPrincipal principal,
                                RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", bindingResult.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/profile/edit/alumni";
        }
        profileService.addExperience(userService.getById(principal.getId()), experienceForm);
        redirectAttributes.addFlashAttribute("success", "Work experience added.");
        return "redirect:/profile/edit/alumni";
    }

    @PostMapping("/profile/experience/{id}/delete")
    public String deleteExperience(@PathVariable Long id,
                                   @AuthenticationPrincipal UserPrincipal principal,
                                   RedirectAttributes redirectAttributes) {
        profileService.deleteExperience(userService.getById(principal.getId()), id);
        redirectAttributes.addFlashAttribute("success", "Experience removed.");
        return "redirect:/profile/edit/alumni";
    }

    @PostMapping("/profile/education")
    public String addEducation(@Valid @ModelAttribute EducationForm educationForm,
                               BindingResult bindingResult,
                               @AuthenticationPrincipal UserPrincipal principal,
                               RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", bindingResult.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/profile/edit/alumni";
        }
        profileService.addEducation(userService.getById(principal.getId()), educationForm);
        redirectAttributes.addFlashAttribute("success", "Education added.");
        return "redirect:/profile/edit/alumni";
    }

    @PostMapping("/profile/education/{id}/delete")
    public String deleteEducation(@PathVariable Long id,
                                  @AuthenticationPrincipal UserPrincipal principal,
                                  RedirectAttributes redirectAttributes) {
        profileService.deleteEducation(userService.getById(principal.getId()), id);
        redirectAttributes.addFlashAttribute("success", "Education entry removed.");
        return "redirect:/profile/edit/alumni";
    }

    private StudentProfileForm toStudentForm(StudentProfile profile) {
        StudentProfileForm form = new StudentProfileForm();
        form.setDepartment(profile.getDepartment());
        form.setGraduationYear(profile.getGraduationYear());
        form.setEnrollmentNumber(profile.getEnrollmentNumber());
        form.setSkills(profile.getSkills());
        form.setBio(profile.getBio());
        form.setCareerInterests(profile.getCareerInterests());
        form.setPhone(profile.getPhone());
        form.setLinkedinUrl(profile.getLinkedinUrl());
        form.setLocation(profile.getLocation());
        form.setEducation(profile.getEducation());
        return form;
    }

    private AlumniProfileForm toAlumniForm(AlumniProfile profile) {
        AlumniProfileForm form = new AlumniProfileForm();
        form.setDepartment(profile.getDepartment());
        form.setGraduationYear(profile.getGraduationYear());
        form.setCurrentCompany(profile.getCurrentCompany());
        form.setJobTitle(profile.getJobTitle());
        form.setExperienceYears(profile.getExperienceYears());
        form.setSkills(profile.getSkills());
        form.setBio(profile.getBio());
        form.setPhone(profile.getPhone());
        form.setLinkedinUrl(profile.getLinkedinUrl());
        form.setLocation(profile.getLocation());
        form.setEducation(profile.getEducation());
        form.setMentoringAvailable(profile.isMentoringAvailable());
        form.setMentorshipAreas(profile.getMentorshipAreas());
        return form;
    }
}
