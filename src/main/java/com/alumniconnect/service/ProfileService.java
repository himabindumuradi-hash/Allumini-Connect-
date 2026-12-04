package com.alumniconnect.service;

import com.alumniconnect.dto.AlumniProfileForm;
import com.alumniconnect.dto.EducationForm;
import com.alumniconnect.dto.ExperienceForm;
import com.alumniconnect.dto.StudentProfileForm;
import com.alumniconnect.entity.*;
import com.alumniconnect.entity.enums.Role;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.exception.ResourceNotFoundException;
import com.alumniconnect.repository.AlumniEducationRepository;
import com.alumniconnect.repository.AlumniExperienceRepository;
import com.alumniconnect.repository.AlumniProfileRepository;
import com.alumniconnect.repository.StudentProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final StudentProfileRepository studentProfileRepository;
    private final AlumniProfileRepository alumniProfileRepository;
    private final AlumniExperienceRepository alumniExperienceRepository;
    private final AlumniEducationRepository alumniEducationRepository;
    private final FileStorageService fileStorageService;
    private final EngagementService engagementService;

    @Transactional(readOnly = true)
    public StudentProfile getStudentProfile(Long userId) {
        return studentProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found."));
    }

    @Transactional(readOnly = true)
    public AlumniProfile getAlumniProfile(Long userId) {
        return alumniProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Alumni profile not found."));
    }

    @Transactional
    public void updateStudentProfile(User user, StudentProfileForm form) {
        if (user.getRole() != Role.STUDENT) {
            throw new BusinessException("This profile form is for students only.");
        }
        StudentProfile profile = getStudentProfile(user.getId());
        profile.setDepartment(form.getDepartment().trim());
        profile.setGraduationYear(form.getGraduationYear());
        profile.setEnrollmentNumber(form.getEnrollmentNumber());
        profile.setSkills(clean(form.getSkills()));
        profile.setBio(clean(form.getBio()));
        profile.setCareerInterests(clean(form.getCareerInterests()));
        profile.setPhone(clean(form.getPhone()));
        profile.setLinkedinUrl(clean(form.getLinkedinUrl()));
        profile.setLocation(clean(form.getLocation()));
        profile.setEducation(clean(form.getEducation()));
        studentProfileRepository.save(profile);
        engagementService.log(user, "PROFILE", user.getFullName() + " updated their student profile");
    }

    @Transactional
    public void updateAlumniProfile(User user, AlumniProfileForm form) {
        if (user.getRole() != Role.ALUMNI) {
            throw new BusinessException("This profile form is for alumni only.");
        }
        AlumniProfile profile = getAlumniProfile(user.getId());
        profile.setDepartment(form.getDepartment().trim());
        profile.setGraduationYear(form.getGraduationYear());
        profile.setCurrentCompany(form.getCurrentCompany().trim());
        profile.setJobTitle(form.getJobTitle().trim());
        profile.setExperienceYears(form.getExperienceYears());
        profile.setSkills(clean(form.getSkills()));
        profile.setBio(clean(form.getBio()));
        profile.setPhone(clean(form.getPhone()));
        profile.setLinkedinUrl(clean(form.getLinkedinUrl()));
        profile.setLocation(clean(form.getLocation()));
        profile.setEducation(clean(form.getEducation()));
        profile.setMentoringAvailable(form.isMentoringAvailable());
        profile.setMentorshipAreas(clean(form.getMentorshipAreas()));
        alumniProfileRepository.save(profile);
        engagementService.log(user, "PROFILE", user.getFullName() + " updated their alumni profile");
    }

    @Transactional
    public String updatePhoto(User user, org.springframework.web.multipart.MultipartFile file) {
        String path = fileStorageService.storePhoto(file);
        if (user.getRole() == Role.STUDENT) {
            StudentProfile profile = getStudentProfile(user.getId());
            fileStorageService.deletePhoto(profile.getProfilePhoto());
            profile.setProfilePhoto(path);
            studentProfileRepository.save(profile);
        } else if (user.getRole() == Role.ALUMNI) {
            AlumniProfile profile = getAlumniProfile(user.getId());
            fileStorageService.deletePhoto(profile.getProfilePhoto());
            profile.setProfilePhoto(path);
            alumniProfileRepository.save(profile);
        } else {
            throw new BusinessException("Administrator accounts do not have a public profile photo.");
        }
        engagementService.log(user, "PROFILE", user.getFullName() + " updated their profile photo");
        return path;
    }

    @Transactional
    public void addExperience(User user, ExperienceForm form) {
        AlumniProfile profile = getAlumniProfile(user.getId());
        AlumniExperience experience = AlumniExperience.builder()
                .alumniProfile(profile)
                .company(form.getCompany().trim())
                .jobTitle(form.getJobTitle().trim())
                .startYear(form.getStartYear())
                .endYear(form.isCurrent() ? null : form.getEndYear())
                .current(form.isCurrent())
                .description(clean(form.getDescription()))
                .build();
        alumniExperienceRepository.save(experience);
    }

    @Transactional
    public void deleteExperience(User user, Long experienceId) {
        AlumniExperience experience = alumniExperienceRepository.findById(experienceId)
                .orElseThrow(() -> new ResourceNotFoundException("Experience entry not found."));
        if (!experience.getAlumniProfile().getUser().getId().equals(user.getId())) {
            throw new BusinessException("You can only edit your own experience.");
        }
        alumniExperienceRepository.delete(experience);
    }

    @Transactional
    public void addEducation(User user, EducationForm form) {
        AlumniProfile profile = getAlumniProfile(user.getId());
        AlumniEducation education = AlumniEducation.builder()
                .alumniProfile(profile)
                .institution(form.getInstitution().trim())
                .degree(clean(form.getDegree()))
                .fieldOfStudy(clean(form.getFieldOfStudy()))
                .startYear(form.getStartYear())
                .endYear(form.getEndYear())
                .build();
        alumniEducationRepository.save(education);
    }

    @Transactional
    public void deleteEducation(User user, Long educationId) {
        AlumniEducation education = alumniEducationRepository.findById(educationId)
                .orElseThrow(() -> new ResourceNotFoundException("Education entry not found."));
        if (!education.getAlumniProfile().getUser().getId().equals(user.getId())) {
            throw new BusinessException("You can only edit your own education.");
        }
        alumniEducationRepository.delete(education);
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
