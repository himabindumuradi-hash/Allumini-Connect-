package com.alumniconnect.service;

import com.alumniconnect.dto.JobForm;
import com.alumniconnect.entity.Job;
import com.alumniconnect.entity.JobApplication;
import com.alumniconnect.entity.User;
import com.alumniconnect.entity.enums.ApplicationStatus;
import com.alumniconnect.entity.enums.NotificationType;
import com.alumniconnect.entity.enums.Role;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.exception.ResourceNotFoundException;
import com.alumniconnect.repository.JobApplicationRepository;
import com.alumniconnect.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class JobService {

    private final JobRepository jobRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;
    private final EngagementService engagementService;

    @Transactional(readOnly = true)
    public List<Job> searchOpenJobs(String keyword, String location, String employmentType) {
        return jobRepository.searchOpenJobs(blankToNull(keyword), blankToNull(location),
                blankToNull(employmentType), LocalDate.now());
    }

    @Transactional(readOnly = true)
    public List<Job> latestJobs(int limit) {
        return jobRepository.findTop5ByActiveTrueAndApplicationDeadlineAfterOrderByCreatedAtDesc(LocalDate.now())
                .stream().limit(limit).toList();
    }

    @Transactional(readOnly = true)
    public Job getJob(Long id) {
        return jobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job posting not found."));
    }

    @Transactional
    public Job createJob(User alumni, JobForm form) {
        if (alumni.getRole() != Role.ALUMNI && alumni.getRole() != Role.ADMIN) {
            throw new BusinessException("Only alumni can post opportunities.");
        }
        if (form.getApplicationDeadline() == null || form.getApplicationDeadline().isBefore(LocalDate.now())) {
            throw new BusinessException("The application deadline must be in the future.");
        }
        Job job = Job.builder()
                .alumni(alumni)
                .jobTitle(form.getJobTitle().trim())
                .company(form.getCompany().trim())
                .location(form.getLocation().trim())
                .jobDescription(form.getJobDescription().trim())
                .eligibility(form.getEligibility())
                .employmentType(form.getEmploymentType() == null || form.getEmploymentType().isBlank()
                        ? "Full-time" : form.getEmploymentType())
                .salaryRange(form.getSalaryRange())
                .applicationDeadline(form.getApplicationDeadline())
                .active(true)
                .build();
        jobRepository.save(job);
        engagementService.log(alumni, "JOB", alumni.getFullName() + " posted " + job.getJobTitle() + " at " + job.getCompany());
        return job;
    }

    @Transactional
    public Job updateJob(Long jobId, JobForm form, User actor) {
        Job job = getJob(jobId);
        requireOwnerOrAdmin(job, actor);
        job.setJobTitle(form.getJobTitle().trim());
        job.setCompany(form.getCompany().trim());
        job.setLocation(form.getLocation().trim());
        job.setJobDescription(form.getJobDescription().trim());
        job.setEligibility(form.getEligibility());
        job.setEmploymentType(form.getEmploymentType());
        job.setSalaryRange(form.getSalaryRange());
        job.setApplicationDeadline(form.getApplicationDeadline());
        jobRepository.save(job);
        return job;
    }

    @Transactional
    public void toggleActive(Long jobId, User actor) {
        Job job = getJob(jobId);
        requireOwnerOrAdmin(job, actor);
        job.setActive(!job.isActive());
        jobRepository.save(job);
    }

    @Transactional
    public void deleteJob(Long jobId, User actor) {
        Job job = getJob(jobId);
        requireOwnerOrAdmin(job, actor);
        jobRepository.delete(job);
        engagementService.log(actor, actor.getRole() == Role.ADMIN ? "MODERATION" : "JOB",
                actor.getFullName() + " deleted the job posting " + job.getJobTitle());
    }

    @Transactional
    public JobApplication apply(User student, Long jobId, MultipartFile resume, String coverNote) {
        if (student.getRole() != Role.STUDENT) {
            throw new BusinessException("Only students can apply to opportunities.");
        }
        Job job = getJob(jobId);
        if (!job.isOpen()) {
            throw new BusinessException("This opportunity is no longer accepting applications.");
        }
        if (jobApplicationRepository.existsByJobIdAndStudentId(jobId, student.getId())) {
            throw new BusinessException("You have already applied to this opportunity.");
        }
        if (resume == null || resume.isEmpty()) {
            throw new BusinessException("Please attach your resume to apply.");
        }
        String resumePath = fileStorageService.storeResume(resume);
        JobApplication application = JobApplication.builder()
                .job(job)
                .student(student)
                .resumePath(resumePath)
                .resumeOriginalName(resume.getOriginalFilename())
                .coverNote(coverNote == null || coverNote.isBlank() ? null : coverNote.trim())
                .applicationStatus(ApplicationStatus.APPLIED)
                .build();
        jobApplicationRepository.save(application);
        notificationService.notify(job.getAlumni(),
                student.getFullName() + " applied for " + job.getJobTitle() + " at " + job.getCompany() + ".",
                NotificationType.JOB, "/jobs/" + job.getId() + "/applications");
        engagementService.log(student, "JOB_APPLICATION",
                student.getFullName() + " applied for " + job.getJobTitle() + " at " + job.getCompany());
        return application;
    }

    @Transactional(readOnly = true)
    public List<JobApplication> applicationsForStudent(Long studentId) {
        return jobApplicationRepository.findByStudentIdOrderByAppliedAtDesc(studentId);
    }

    @Transactional(readOnly = true)
    public List<JobApplication> applicationsForJob(Long jobId, User actor) {
        Job job = getJob(jobId);
        requireOwnerOrAdmin(job, actor);
        return jobApplicationRepository.findByJobIdOrderByAppliedAtDesc(jobId);
    }

    @Transactional(readOnly = true)
    public long countApplications(Long jobId) {
        return jobApplicationRepository.countByJobId(jobId);
    }

    @Transactional(readOnly = true)
    public boolean hasApplied(Long jobId, Long studentId) {
        return jobApplicationRepository.existsByJobIdAndStudentId(jobId, studentId);
    }

    @Transactional(readOnly = true)
    public JobApplication applicationForStudent(Long jobId, Long studentId) {
        return jobApplicationRepository.findByJobIdAndStudentId(jobId, studentId).orElse(null);
    }

    @Transactional
    public void updateApplicationStatus(Long applicationId, ApplicationStatus status, User actor) {
        JobApplication application = jobApplicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found."));
        requireOwnerOrAdmin(application.getJob(), actor);
        application.setApplicationStatus(status);
        jobApplicationRepository.save(application);
        notificationService.notify(application.getStudent(),
                "Your application for " + application.getJob().getJobTitle() + " is now " + status.getLabel().toLowerCase() + ".",
                NotificationType.JOB, "/jobs/my-applications");
        engagementService.log(actor, "JOB_APPLICATION",
                actor.getFullName() + " updated an application status to " + status.getLabel());
    }

    @Transactional(readOnly = true)
    public List<Job> jobsByAlumni(Long alumniId) {
        return jobRepository.findByAlumniIdOrderByCreatedAtDesc(alumniId);
    }

    @Transactional(readOnly = true)
    public List<String> employmentTypes() {
        return jobRepository.findDistinctEmploymentTypes();
    }

    @Transactional(readOnly = true)
    public long openJobCount() {
        return jobRepository.countByActiveTrueAndApplicationDeadlineAfter(LocalDate.now());
    }

    @Transactional(readOnly = true)
    public long totalJobCount() {
        return jobRepository.count();
    }

    @Transactional(readOnly = true)
    public long applicationsCountForAlumni(Long alumniId) {
        return jobApplicationRepository.countByJobAlumniId(alumniId);
    }

    @Transactional(readOnly = true)
    public long applicationsCountForStudent(Long studentId) {
        return jobApplicationRepository.countByStudentId(studentId);
    }

    @Transactional(readOnly = true)
    public long applicationsCount() {
        return jobApplicationRepository.count();
    }

    private void requireOwnerOrAdmin(Job job, User actor) {
        boolean owner = job.getAlumni().getId().equals(actor.getId());
        if (!owner && actor.getRole() != Role.ADMIN) {
            throw new BusinessException("You are not allowed to manage this job posting.");
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
