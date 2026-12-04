package com.alumniconnect.controller;

import com.alumniconnect.dto.JobForm;
import com.alumniconnect.entity.Job;
import com.alumniconnect.entity.JobApplication;
import com.alumniconnect.entity.User;
import com.alumniconnect.entity.enums.ApplicationStatus;
import com.alumniconnect.entity.enums.Role;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.security.UserPrincipal;
import com.alumniconnect.service.JobService;
import com.alumniconnect.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Controller
@RequiredArgsConstructor
public class JobController {

    private final JobService jobService;
    private final UserService userService;

    @GetMapping("/jobs")
    public String jobs(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) String location,
                       @RequestParam(required = false) String employmentType,
                       @AuthenticationPrincipal UserPrincipal principal,
                       Model model) {
        User current = userService.getById(principal.getId());
        List<Job> jobs = jobService.searchOpenJobs(keyword, location, employmentType);
        Set<Long> appliedJobIds = new HashSet<>();
        if (current.getRole() == Role.STUDENT) {
            jobService.applicationsForStudent(current.getId()).forEach(a -> appliedJobIds.add(a.getJob().getId()));
        }
        model.addAttribute("jobs", jobs);
        model.addAttribute("employmentTypes", jobService.employmentTypes());
        model.addAttribute("keyword", keyword);
        model.addAttribute("location", location);
        model.addAttribute("employmentType", employmentType);
        model.addAttribute("appliedJobIds", appliedJobIds);
        model.addAttribute("isStudent", current.getRole() == Role.STUDENT);
        model.addAttribute("canPost", current.getRole() == Role.ALUMNI);
        model.addAttribute("resultCount", jobs.size());
        return "jobs/list";
    }

    @GetMapping("/jobs/{id}")
    public String jobDetail(@PathVariable Long id,
                            @AuthenticationPrincipal UserPrincipal principal,
                            Model model) {
        User current = userService.getById(principal.getId());
        Job job = jobService.getJob(id);
        JobApplication application = current.getRole() == Role.STUDENT
                ? jobService.applicationForStudent(id, current.getId()) : null;
        boolean owner = job.getAlumni().getId().equals(current.getId());
        model.addAttribute("job", job);
        // NOTE: "application" is a reserved Thymeleaf variable (servlet-context attribute map),
        // so the model attribute must use a different name to be visible in the template.
        model.addAttribute("jobApplication", application);
        model.addAttribute("owner", owner);
        model.addAttribute("isStudent", current.getRole() == Role.STUDENT);
        model.addAttribute("applicationCount", jobService.countApplications(id));
        return "jobs/detail";
    }

    @GetMapping("/jobs/new")
    public String newJob(@AuthenticationPrincipal UserPrincipal principal,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        User current = userService.getById(principal.getId());
        if (current.getRole() != Role.ALUMNI) {
            redirectAttributes.addFlashAttribute("error", "Only alumni can post opportunities.");
            return "redirect:/jobs";
        }
        model.addAttribute("jobForm", new JobForm());
        model.addAttribute("editing", false);
        return "jobs/form";
    }

    @PostMapping("/jobs")
    public String createJob(@Valid @ModelAttribute("jobForm") JobForm jobForm,
                            BindingResult bindingResult,
                            @AuthenticationPrincipal UserPrincipal principal,
                            Model model,
                            RedirectAttributes redirectAttributes) {
        User current = userService.getById(principal.getId());
        if (bindingResult.hasErrors()) {
            model.addAttribute("editing", false);
            return "jobs/form";
        }
        try {
            Job job = jobService.createJob(current, jobForm);
            redirectAttributes.addFlashAttribute("success", "Opportunity published successfully.");
            return "redirect:/jobs/" + job.getId();
        } catch (BusinessException ex) {
            model.addAttribute("editing", false);
            model.addAttribute("error", ex.getMessage());
            return "jobs/form";
        }
    }

    @GetMapping("/jobs/{id}/edit")
    public String editJob(@PathVariable Long id,
                          @AuthenticationPrincipal UserPrincipal principal,
                          Model model,
                          RedirectAttributes redirectAttributes) {
        User current = userService.getById(principal.getId());
        Job job = jobService.getJob(id);
        if (!job.getAlumni().getId().equals(current.getId()) && current.getRole() != Role.ADMIN) {
            redirectAttributes.addFlashAttribute("error", "You are not allowed to edit this job.");
            return "redirect:/jobs/" + id;
        }
        JobForm form = new JobForm();
        form.setJobTitle(job.getJobTitle());
        form.setCompany(job.getCompany());
        form.setLocation(job.getLocation());
        form.setJobDescription(job.getJobDescription());
        form.setEligibility(job.getEligibility());
        form.setEmploymentType(job.getEmploymentType());
        form.setSalaryRange(job.getSalaryRange());
        form.setApplicationDeadline(job.getApplicationDeadline());
        model.addAttribute("jobForm", form);
        model.addAttribute("job", job);
        model.addAttribute("editing", true);
        return "jobs/form";
    }

    @PostMapping("/jobs/{id}/edit")
    public String updateJob(@PathVariable Long id,
                            @Valid @ModelAttribute("jobForm") JobForm jobForm,
                            BindingResult bindingResult,
                            @AuthenticationPrincipal UserPrincipal principal,
                            Model model,
                            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("job", jobService.getJob(id));
            model.addAttribute("editing", true);
            return "jobs/form";
        }
        try {
            jobService.updateJob(id, jobForm, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Job posting updated.");
            return "redirect:/jobs/" + id;
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/jobs/" + id;
        }
    }

    @PostMapping("/jobs/{id}/toggle")
    public String toggle(@PathVariable Long id,
                         @AuthenticationPrincipal UserPrincipal principal,
                         RedirectAttributes redirectAttributes) {
        try {
            jobService.toggleActive(id, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Job posting status updated.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/jobs/" + id;
    }

    @PostMapping("/jobs/{id}/delete")
    public String delete(@PathVariable Long id,
                         @AuthenticationPrincipal UserPrincipal principal,
                         RedirectAttributes redirectAttributes) {
        try {
            jobService.deleteJob(id, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Job posting deleted.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/jobs";
    }

    @PostMapping("/jobs/{id}/apply")
    public String apply(@PathVariable Long id,
                        @RequestParam("resume") MultipartFile resume,
                        @RequestParam(required = false) String coverNote,
                        @AuthenticationPrincipal UserPrincipal principal,
                        RedirectAttributes redirectAttributes) {
        try {
            jobService.apply(userService.getById(principal.getId()), id, resume, coverNote);
            redirectAttributes.addFlashAttribute("success", "Application submitted successfully.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/jobs/" + id;
    }

    @GetMapping("/jobs/my-applications")
    public String myApplications(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        User current = userService.getById(principal.getId());
        if (current.getRole() != Role.STUDENT) {
            return "redirect:/jobs";
        }
        List<JobApplication> applications = jobService.applicationsForStudent(current.getId());
        model.addAttribute("applications", applications);
        return "jobs/my-applications";
    }

    @GetMapping("/jobs/{id}/applications")
    public String jobApplications(@PathVariable Long id,
                                  @AuthenticationPrincipal UserPrincipal principal,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        try {
            List<JobApplication> applications = jobService.applicationsForJob(id, userService.getById(principal.getId()));
            model.addAttribute("job", jobService.getJob(id));
            model.addAttribute("applications", applications);
            model.addAttribute("statuses", ApplicationStatus.values());
            return "jobs/applications";
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/jobs";
        }
    }

    @PostMapping("/jobs/applications/{id}/status")
    public String updateApplicationStatus(@PathVariable Long id,
                                          @RequestParam ApplicationStatus status,
                                          @RequestParam Long jobId,
                                          @AuthenticationPrincipal UserPrincipal principal,
                                          RedirectAttributes redirectAttributes) {
        try {
            jobService.updateApplicationStatus(id, status, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Application status updated.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/jobs/" + jobId + "/applications";
    }
}
