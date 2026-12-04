package com.alumniconnect.controller;

import com.alumniconnect.entity.AlumniProfile;
import com.alumniconnect.entity.StudentProfile;
import com.alumniconnect.entity.User;
import com.alumniconnect.security.UserPrincipal;
import com.alumniconnect.service.ConnectionService;
import com.alumniconnect.service.DirectoryService;
import com.alumniconnect.service.StudentDirectoryService;
import com.alumniconnect.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class DirectoryController {

    private final DirectoryService directoryService;
    private final StudentDirectoryService studentDirectoryService;
    private final ConnectionService connectionService;
    private final UserService userService;

    @GetMapping("/directory")
    public String directory(@RequestParam(required = false) String keyword,
                            @RequestParam(required = false) String department,
                            @RequestParam(required = false) Integer graduationYear,
                            @RequestParam(required = false) String company,
                            @RequestParam(required = false) String skill,
                            @RequestParam(defaultValue = "false") boolean mentorsOnly,
                            @RequestParam(defaultValue = "false") boolean verifiedOnly,
                            @AuthenticationPrincipal UserPrincipal principal,
                            Model model) {
        User current = userService.getById(principal.getId());
        List<AlumniProfile> results = directoryService.searchAlumni(
                keyword, department, graduationYear, company, skill, mentorsOnly, verifiedOnly);

        Map<Long, String> statuses = new HashMap<>();
        for (AlumniProfile profile : results) {
            statuses.put(profile.getUser().getId(),
                    connectionService.statusBetween(current.getId(), profile.getUser().getId()));
        }

        model.addAttribute("alumni", results);
        model.addAttribute("statuses", statuses);
        model.addAttribute("departments", directoryService.departments());
        model.addAttribute("graduationYears", directoryService.graduationYears());
        model.addAttribute("companies", directoryService.companies());
        model.addAttribute("keyword", keyword);
        model.addAttribute("department", department);
        model.addAttribute("graduationYear", graduationYear);
        model.addAttribute("company", company);
        model.addAttribute("skill", skill);
        model.addAttribute("mentorsOnly", mentorsOnly);
        model.addAttribute("verifiedOnly", verifiedOnly);
        model.addAttribute("resultCount", results.size());
        return "directory/alumni";
    }

    @GetMapping("/students")
    public String students(@RequestParam(required = false) String keyword,
                           @AuthenticationPrincipal UserPrincipal principal,
                           Model model) {
        User current = userService.getById(principal.getId());
        List<StudentProfile> results = studentDirectoryService.search(keyword);
        model.addAttribute("students", results);
        model.addAttribute("keyword", keyword);
        model.addAttribute("resultCount", results.size());
        model.addAttribute("currentUserId", current.getId());
        return "directory/students";
    }
}
