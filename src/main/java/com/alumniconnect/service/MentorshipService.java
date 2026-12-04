package com.alumniconnect.service;

import com.alumniconnect.dto.MentorMatch;
import com.alumniconnect.entity.AlumniProfile;
import com.alumniconnect.entity.MentorshipRequest;
import com.alumniconnect.entity.StudentProfile;
import com.alumniconnect.entity.User;
import com.alumniconnect.entity.enums.NotificationType;
import com.alumniconnect.entity.enums.RequestStatus;
import com.alumniconnect.entity.enums.Role;
import com.alumniconnect.entity.enums.VerificationStatus;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.exception.ResourceNotFoundException;
import com.alumniconnect.repository.AlumniProfileRepository;
import com.alumniconnect.repository.MentorshipRequestRepository;
import com.alumniconnect.repository.StudentProfileRepository;
import com.alumniconnect.repository.UserRepository;
import com.alumniconnect.util.TextUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MentorshipService {

    private final MentorshipRequestRepository mentorshipRequestRepository;
    private final AlumniProfileRepository alumniProfileRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final EngagementService engagementService;

    /**
     * Rule-based mentor recommendation. The score is intentionally transparent:
     * department 35, shared skills up to 25, career interest overlap up to 20,
     * experience up to 10 and verification 5. No machine learning is used.
     */
    @Transactional(readOnly = true)
    public List<MentorMatch> recommendMentors(User student, int limit) {
        StudentProfile studentProfile = studentProfileRepository.findByUserId(student.getId()).orElse(null);
        List<AlumniProfile> mentors = alumniProfileRepository.findActiveMentors(
                com.alumniconnect.entity.enums.AccountStatus.ACTIVE);

        List<MentorMatch> matches = new ArrayList<>();
        for (AlumniProfile mentor : mentors) {
            if (mentor.getUser().getId().equals(student.getId())) {
                continue;
            }
            List<String> reasons = new ArrayList<>();
            int score = 0;

            if (studentProfile != null && studentProfile.getDepartment() != null
                    && studentProfile.getDepartment().equalsIgnoreCase(mentor.getDepartment())) {
                score += 35;
                reasons.add("Same department · " + mentor.getDepartment());
            }

            Set<String> studentSkills = TextUtils.normalizeSkills(
                    studentProfile != null ? studentProfile.getSkills() : null);
            Set<String> mentorSkills = TextUtils.normalizeSkills(mentor.getSkills());
            List<String> shared = mentorSkills.stream().filter(studentSkills::contains).toList();
            if (!shared.isEmpty()) {
                int skillScore = Math.min(25, shared.size() * 8);
                score += skillScore;
                reasons.add(shared.size() + " shared skill" + (shared.size() == 1 ? "" : "s") + " · "
                        + String.join(", ", capitalize(shared)));
            }

            Set<String> interests = TextUtils.normalizeSkills(
                    studentProfile != null ? studentProfile.getCareerInterests() : null);
            Set<String> mentorFocus = new HashSet<>(mentorSkills);
            mentorFocus.addAll(TextUtils.normalizeSkills(mentor.getMentorshipAreas()));
            mentorFocus.addAll(TextUtils.normalizeSkills(mentor.getJobTitle()));
            List<String> sharedInterests = interests.stream().filter(mentorFocus::contains).toList();
            if (!sharedInterests.isEmpty()) {
                int interestScore = Math.min(20, sharedInterests.size() * 7);
                score += interestScore;
                reasons.add("Career interest overlap · " + String.join(", ", capitalize(sharedInterests)));
            }

            int years = mentor.getExperienceYears() != null ? mentor.getExperienceYears() : 0;
            if (years > 0) {
                int expScore = Math.min(10, years * 2);
                score += expScore;
                reasons.add(years + " year" + (years == 1 ? "" : "s") + " of industry experience");
            }

            if (mentor.getVerificationStatus() == VerificationStatus.VERIFIED) {
                score += 5;
                reasons.add("Verified alumni");
            }

            if (reasons.isEmpty()) {
                reasons.add("Available mentor · " + (mentor.getJobTitle() != null ? mentor.getJobTitle() : "Alumni volunteer"));
            }

            matches.add(new MentorMatch(mentor.getUser(), mentor, Math.min(score, 100), reasons));
        }

        matches.sort(Comparator.comparingInt(MentorMatch::getScore).reversed()
                .thenComparing(m -> m.getAlumni().getFullName()));
        return matches.stream().limit(limit).toList();
    }

    private List<String> capitalize(List<String> values) {
        return values.stream()
                .map(v -> v.isEmpty() ? v : Character.toUpperCase(v.charAt(0)) + v.substring(1))
                .collect(Collectors.toList());
    }

    @Transactional
    public MentorshipRequest sendRequest(User student, Long alumniId, String message) {
        if (student.getRole() != Role.STUDENT) {
            throw new BusinessException("Only students can request mentorship.");
        }
        User alumni = userRepository.findById(alumniId)
                .orElseThrow(() -> new ResourceNotFoundException("Mentor not found."));
        if (alumni.getRole() != Role.ALUMNI || alumni.getAlumniProfile() == null) {
            throw new BusinessException("The selected user is not an alumni mentor.");
        }
        if (!alumni.getAlumniProfile().isMentoringAvailable()) {
            throw new BusinessException("This alumnus is not accepting mentorship requests right now.");
        }
        if (mentorshipRequestRepository.existsByStudentIdAndAlumniIdAndStatus(student.getId(), alumniId, RequestStatus.PENDING)) {
            throw new BusinessException("You already have a pending mentorship request with " + alumni.getFullName() + ".");
        }
        if (mentorshipRequestRepository.existsByStudentIdAndAlumniIdAndStatus(student.getId(), alumniId, RequestStatus.ACCEPTED)) {
            throw new BusinessException("You are already being mentored by " + alumni.getFullName() + ".");
        }

        MentorshipRequest request = MentorshipRequest.builder()
                .student(student)
                .alumni(alumni)
                .message(message.trim())
                .status(RequestStatus.PENDING)
                .build();
        mentorshipRequestRepository.save(request);

        notificationService.notify(alumni,
                student.getFullName() + " requested mentorship from you.",
                NotificationType.MENTORSHIP, "/mentorship");
        engagementService.log(student, "MENTORSHIP",
                student.getFullName() + " requested mentorship from " + alumni.getFullName());
        return request;
    }

    @Transactional
    public void respond(Long requestId, User alumni, boolean accept) {
        MentorshipRequest request = mentorshipRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Mentorship request not found."));
        if (!request.getAlumni().getId().equals(alumni.getId())) {
            throw new BusinessException("You can only respond to mentorship requests addressed to you.");
        }
        if (request.getStatus() != RequestStatus.PENDING) {
            throw new BusinessException("This mentorship request has already been handled.");
        }
        request.setStatus(accept ? RequestStatus.ACCEPTED : RequestStatus.REJECTED);
        request.setRespondedAt(LocalDateTime.now());
        mentorshipRequestRepository.save(request);

        notificationService.notify(request.getStudent(),
                alumni.getFullName() + (accept ? " accepted your mentorship request." : " declined your mentorship request."),
                NotificationType.MENTORSHIP, "/mentorship");
        engagementService.log(alumni, "MENTORSHIP",
                alumni.getFullName() + (accept ? " accepted" : " declined") + " a mentorship request from "
                        + request.getStudent().getFullName());
    }

    @Transactional
    public void complete(Long requestId, User currentUser) {
        MentorshipRequest request = mentorshipRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Mentorship request not found."));
        if (!request.getAlumni().getId().equals(currentUser.getId())
                && !request.getStudent().getId().equals(currentUser.getId())) {
            throw new BusinessException("You are not part of this mentorship.");
        }
        request.setStatus(RequestStatus.COMPLETED);
        mentorshipRequestRepository.save(request);
    }

    @Transactional(readOnly = true)
    public List<MentorshipRequest> studentRequests(Long studentId) {
        return mentorshipRequestRepository.findByStudentIdOrderByCreatedAtDesc(studentId);
    }

    @Transactional(readOnly = true)
    public List<MentorshipRequest> alumniRequests(Long alumniId) {
        return mentorshipRequestRepository.findByAlumniIdOrderByCreatedAtDesc(alumniId);
    }

    @Transactional(readOnly = true)
    public long pendingForAlumni(Long alumniId) {
        return mentorshipRequestRepository.countByAlumniIdAndStatus(alumniId, RequestStatus.PENDING);
    }

    @Transactional(readOnly = true)
    public long activeForStudent(Long studentId) {
        return mentorshipRequestRepository.countByStudentIdAndStatus(studentId, RequestStatus.ACCEPTED);
    }

    @Transactional(readOnly = true)
    public String latestStatus(Long studentId, Long alumniId) {
        return mentorshipRequestRepository.findByStudentIdOrderByCreatedAtDesc(studentId).stream()
                .filter(r -> r.getAlumni().getId().equals(alumniId))
                .map(r -> r.getStatus().name())
                .findFirst()
                .orElse("NONE");
    }
}
