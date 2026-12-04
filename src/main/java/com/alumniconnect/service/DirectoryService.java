package com.alumniconnect.service;

import com.alumniconnect.entity.AlumniProfile;
import com.alumniconnect.entity.User;
import com.alumniconnect.entity.enums.AccountStatus;
import com.alumniconnect.entity.enums.Role;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.repository.AlumniProfileRepository;
import com.alumniconnect.repository.StudentProfileRepository;
import com.alumniconnect.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class DirectoryService {

    private final AlumniProfileRepository alumniProfileRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<AlumniProfile> searchAlumni(String keyword, String department, Integer graduationYear,
                                            String company, String skill, boolean mentorsOnly, boolean verifiedOnly) {
        return alumniProfileRepository.searchDirectory(
                blankToNull(keyword), blankToNull(department), graduationYear,
                blankToNull(company), blankToNull(skill), mentorsOnly, verifiedOnly, AccountStatus.ACTIVE);
    }

    @Transactional(readOnly = true)
    public List<AlumniProfile> featuredAlumni(int limit) {
        return alumniProfileRepository.searchDirectory(null, null, null, null, null, false, false, AccountStatus.ACTIVE)
                .stream().limit(limit).toList();
    }

    @Transactional(readOnly = true)
    public List<String> departments() {
        return alumniProfileRepository.findDistinctDepartments();
    }

    @Transactional(readOnly = true)
    public List<Integer> graduationYears() {
        return alumniProfileRepository.findDistinctGraduationYears();
    }

    @Transactional(readOnly = true)
    public List<String> companies() {
        return alumniProfileRepository.findDistinctCompanies();
    }

    @Transactional(readOnly = true)
    public AlumniProfile getAlumniProfile(Long userId) {
        return alumniProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException("Alumni profile not found."));
    }

    @Transactional(readOnly = true)
    public Optional<AlumniProfile> findAlumniProfile(Long userId) {
        return alumniProfileRepository.findByUserId(userId);
    }

    @Transactional(readOnly = true)
    public List<User> allAlumni() {
        return userRepository.findActiveByRole(Role.ALUMNI);
    }

    @Transactional(readOnly = true)
    public List<User> allStudents() {
        return userRepository.findActiveByRole(Role.STUDENT);
    }

    @Transactional(readOnly = true)
    public List<AlumniProfile> mentors() {
        return alumniProfileRepository.findActiveMentors(AccountStatus.ACTIVE);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
