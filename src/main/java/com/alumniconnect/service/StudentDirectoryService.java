package com.alumniconnect.service;

import com.alumniconnect.entity.StudentProfile;
import com.alumniconnect.repository.StudentProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StudentDirectoryService {

    private final StudentProfileRepository studentProfileRepository;

    @Transactional(readOnly = true)
    public List<StudentProfile> search(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return studentProfileRepository.findAll().stream()
                    .sorted((a, b) -> a.getUser().getFullName().compareToIgnoreCase(b.getUser().getFullName()))
                    .toList();
        }
        return studentProfileRepository.search(keyword.trim());
    }
}
