package com.alumniconnect.controller;

import com.alumniconnect.entity.JobApplication;
import com.alumniconnect.entity.User;
import com.alumniconnect.entity.enums.Role;
import com.alumniconnect.exception.ResourceNotFoundException;
import com.alumniconnect.repository.JobApplicationRepository;
import com.alumniconnect.security.UserPrincipal;
import com.alumniconnect.service.FileStorageService;
import com.alumniconnect.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.nio.charset.StandardCharsets;

@Controller
@RequiredArgsConstructor
public class FileController {

    private final FileStorageService fileStorageService;
    private final JobApplicationRepository jobApplicationRepository;
    private final UserService userService;

    @GetMapping("/files/photos/{filename:.+}")
    public ResponseEntity<Resource> photo(@PathVariable String filename) {
        Resource resource = fileStorageService.loadPhoto(filename);
        MediaType mediaType = MediaTypeFactory.getMediaType(resource)
                .orElse(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CACHE_CONTROL, "max-age=86400, public")
                .body(resource);
    }

    @GetMapping("/files/resume/{applicationId}")
    public ResponseEntity<Resource> resume(@PathVariable Long applicationId,
                                           @AuthenticationPrincipal UserPrincipal principal) {
        JobApplication application = jobApplicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found."));
        User current = userService.getById(principal.getId());
        boolean isOwner = application.getStudent().getId().equals(current.getId());
        boolean isPoster = application.getJob().getAlumni().getId().equals(current.getId());
        boolean isAdmin = current.getRole() == Role.ADMIN;
        if (!isOwner && !isPoster && !isAdmin) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "You are not allowed to access this resume.");
        }
        Resource resource = fileStorageService.load(application.getResumePath());
        String filename = application.getResumeOriginalName() != null
                ? application.getResumeOriginalName() : "resume.pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(filename, StandardCharsets.UTF_8).build().toString())
                .body(resource);
    }
}
