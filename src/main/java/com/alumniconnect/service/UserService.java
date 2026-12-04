package com.alumniconnect.service;

import com.alumniconnect.dto.ProfileCompletion;
import com.alumniconnect.dto.RegisterForm;
import com.alumniconnect.entity.*;
import com.alumniconnect.entity.enums.*;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.exception.ResourceNotFoundException;
import com.alumniconnect.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final AlumniProfileRepository alumniProfileRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EngagementService engagementService;

    @Value("${app.password-reset-expose-link:false}")
    private boolean exposeResetLink;

    @Transactional
    public User register(RegisterForm form) {
        if (form.getRole() == null || form.getRole() == Role.ADMIN) {
            throw new BusinessException("Please choose Student or Alumni as your registration type.");
        }
        if (!form.getPassword().equals(form.getConfirmPassword())) {
            throw new BusinessException("Passwords do not match.");
        }
        String email = form.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("An account with this email address already exists. Try signing in instead.");
        }
        if (form.getRole() == Role.STUDENT && (form.getEnrollmentNumber() == null || form.getEnrollmentNumber().isBlank())) {
            throw new BusinessException("Enrollment number is required for student registration.");
        }

        User user = User.builder()
                .fullName(form.getFullName().trim())
                .email(email)
                .password(passwordEncoder.encode(form.getPassword()))
                .role(form.getRole())
                .accountStatus(AccountStatus.ACTIVE)
                .build();
        user = userRepository.save(user);

        if (form.getRole() == Role.STUDENT) {
            StudentProfile profile = StudentProfile.builder()
                    .user(user)
                    .department(form.getDepartment().trim())
                    .graduationYear(form.getGraduationYear())
                    .enrollmentNumber(form.getEnrollmentNumber())
                    .build();
            user.setStudentProfile(studentProfileRepository.save(profile));
        } else {
            AlumniProfile profile = AlumniProfile.builder()
                    .user(user)
                    .department(form.getDepartment().trim())
                    .graduationYear(form.getGraduationYear())
                    .verificationStatus(VerificationStatus.PENDING)
                    .mentoringAvailable(true)
                    .build();
            user.setAlumniProfile(alumniProfileRepository.save(profile));
        }

        engagementService.log(user, "REGISTRATION",
                user.getFullName() + " joined AlumniConnect as " + user.getRole().getLabel().toLowerCase());
        log.info("New {} account created: {}", user.getRole(), user.getEmail());
        return user;
    }

    @Transactional(readOnly = true)
    public User getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @Transactional(readOnly = true)
    public User getByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @Transactional(readOnly = true)
    public User getByEmailOrNull(String email) {
        return userRepository.findByEmailIgnoreCase(email).orElse(null);
    }

    @Transactional
    public void recordLogin(String email) {
        userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
            user.setLastLoginAt(LocalDateTime.now());
            userRepository.save(user);
        });
    }

    @Transactional
    public void changePassword(User user, String currentPassword, String newPassword, String confirmPassword) {
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new BusinessException("Your current password is incorrect.");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new BusinessException("The new passwords do not match.");
        }
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new BusinessException("Choose a new password that is different from your current one.");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        engagementService.log(user, "SECURITY", user.getFullName() + " changed their password");
    }

    @Transactional
    public Optional<String> createPasswordResetToken(String email) {
        User user = userRepository.findByEmailIgnoreCase(email.trim()).orElse(null);
        if (user == null || !user.isActive()) {
            return Optional.empty();
        }
        passwordResetTokenRepository.deleteByUserId(user.getId());
        String token = UUID.randomUUID().toString().replace("-", "");
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .user(user)
                .token(token)
                .expiresAt(LocalDateTime.now().plusMinutes(30))
                .build();
        passwordResetTokenRepository.save(resetToken);
        log.info("Password reset link for {}: /reset-password?token={}", user.getEmail(), token);
        return Optional.of(token);
    }

    @Transactional
    public void resetPassword(String token, String newPassword, String confirmPassword) {
        PasswordResetToken resetToken = passwordResetTokenRepository.findByToken(token)
                .orElseThrow(() -> new BusinessException("This reset link is invalid or has already been used."));
        if (resetToken.isUsed() || resetToken.isExpired()) {
            throw new BusinessException("This reset link has expired. Please request a new one.");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new BusinessException("Passwords do not match.");
        }
        User user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);
        engagementService.log(user, "SECURITY", user.getFullName() + " reset their password");
    }

    public boolean isResetLinkExposed() {
        return exposeResetLink;
    }

    @Transactional
    public void setAccountStatus(Long userId, AccountStatus status, User admin) {
        User user = getById(userId);
        if (user.getRole() == Role.ADMIN && status == AccountStatus.INACTIVE) {
            throw new BusinessException("Administrator accounts cannot be deactivated.");
        }
        user.setAccountStatus(status);
        userRepository.save(user);
        engagementService.log(admin, "ADMIN",
                admin.getFullName() + " set " + user.getFullName() + "'s account to " + status.name().toLowerCase());
    }

    @Transactional
    public void setVerificationStatus(Long userId, VerificationStatus status, User admin) {
        User user = getById(userId);
        if (user.getRole() != Role.ALUMNI || user.getAlumniProfile() == null) {
            throw new BusinessException("Only alumni profiles can be verified.");
        }
        user.getAlumniProfile().setVerificationStatus(status);
        alumniProfileRepository.save(user.getAlumniProfile());
        engagementService.log(admin, "ADMIN",
                admin.getFullName() + " marked " + user.getFullName() + " as " + status.getLabel());
    }

    @Transactional(readOnly = true)
    public ProfileCompletion profileCompletion(User user) {
        List<String> completed = new ArrayList<>();
        List<String> missing = new ArrayList<>();

        if (user.getProfilePhoto() != null && !user.getProfilePhoto().isBlank()) {
            completed.add("Profile photo");
        } else {
            missing.add("Add a profile photo");
        }

        if (user.getRole() == Role.STUDENT && user.getStudentProfile() != null) {
            StudentProfile p = user.getStudentProfile();
            check(completed, missing, p.getDepartment(), "Add your department");
            check(completed, missing, p.getGraduationYear(), "Add your graduation year");
            check(completed, missing, p.getEnrollmentNumber(), "Add your enrollment number");
            check(completed, missing, p.getSkills(), "List your skills");
            check(completed, missing, p.getBio(), "Write a short bio");
            check(completed, missing, p.getCareerInterests(), "Add career interests");
            check(completed, missing, p.getEducation(), "Add your education");
            check(completed, missing, p.getPhone(), "Add a contact number");
            check(completed, missing, p.getLinkedinUrl(), "Link your LinkedIn profile");
            check(completed, missing, p.getLocation(), "Add your location");
        } else if (user.getRole() == Role.ALUMNI && user.getAlumniProfile() != null) {
            AlumniProfile p = user.getAlumniProfile();
            check(completed, missing, p.getDepartment(), "Add your department");
            check(completed, missing, p.getGraduationYear(), "Add your graduation year");
            check(completed, missing, p.getCurrentCompany(), "Add your current company");
            check(completed, missing, p.getJobTitle(), "Add your job title");
            check(completed, missing, p.getExperienceYears(), "Add years of experience");
            check(completed, missing, p.getSkills(), "List your skills");
            check(completed, missing, p.getBio(), "Write a professional bio");
            check(completed, missing, p.getEducation(), "Add your education");
            check(completed, missing, p.getPhone(), "Add a contact number");
            check(completed, missing, p.getLinkedinUrl(), "Link your LinkedIn profile");
            check(completed, missing, p.getLocation(), "Add your location");
            if (p.isMentoringAvailable()) {
                check(completed, missing, p.getMentorshipAreas(), "Describe your mentorship areas");
            }
            if (!p.getExperiences().isEmpty()) {
                completed.add("Work experience");
            } else {
                missing.add("Add work experience");
            }
            if (!p.getEducations().isEmpty()) {
                completed.add("Education history");
            } else {
                missing.add("Add education history");
            }
        } else if (user.getRole() == Role.ADMIN) {
            return new ProfileCompletion(100, List.of("Administrator profile"), List.of());
        }

        int total = completed.size() + missing.size();
        int percentage = total == 0 ? 0 : Math.round((completed.size() * 100f) / total);
        return new ProfileCompletion(percentage, completed, missing);
    }

    private void check(List<String> completed, List<String> missing, Object value, String missingLabel) {
        if (value != null && !value.toString().isBlank()) {
            completed.add(missingLabel.replace("Add ", "").replace("List ", "").replace("Write ", "").replace("Link ", ""));
        } else {
            missing.add(missingLabel);
        }
    }

    @Transactional(readOnly = true)
    public List<User> searchUsers(String keyword, Role role, AccountStatus status) {
        String cleaned = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        return userRepository.search(cleaned, role, status);
    }

    @Transactional(readOnly = true)
    public List<User> allUsers() {
        return userRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public long countAll() {
        return userRepository.count();
    }
}
