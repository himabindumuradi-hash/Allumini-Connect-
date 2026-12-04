package com.alumniconnect.service;

import com.alumniconnect.exception.BusinessException;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
public class FileStorageService {

    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");
    private static final Set<String> RESUME_EXTENSIONS = Set.of("pdf", "doc", "docx");

    private final Path root;
    private final long maxPhotoBytes;
    private final long maxResumeBytes;

    public FileStorageService(@Value("${app.upload.dir:uploads}") String uploadDir,
                              @Value("${app.max-photo-size-mb:3}") long maxPhotoMb,
                              @Value("${app.max-resume-size-mb:5}") long maxResumeMb) {
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.maxPhotoBytes = maxPhotoMb * 1024 * 1024;
        this.maxResumeBytes = maxResumeMb * 1024 * 1024;
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(root.resolve("photos"));
            Files.createDirectories(root.resolve("resumes"));
            log.info("Upload directory ready at {}", root);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not create upload directory " + root, ex);
        }
    }

    public String storePhoto(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Please choose an image to upload.");
        }
        if (file.getSize() > maxPhotoBytes) {
            throw new BusinessException("Profile photos must be smaller than " + (maxPhotoBytes / 1024 / 1024) + " MB.");
        }
        String extension = extensionOf(file.getOriginalFilename());
        if (!IMAGE_EXTENSIONS.contains(extension)) {
            throw new BusinessException("Only JPG, PNG or WEBP images are allowed.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new BusinessException("The uploaded file does not look like an image.");
        }
        String stored = store(file, "photos", extension);
        return stored.substring(stored.indexOf('/') + 1);
    }

    public Resource loadPhoto(String filename) {
        return load("photos/" + filename);
    }

    public void deletePhoto(String filename) {
        delete("photos/" + filename);
    }

    public String storeResume(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Please attach your resume (PDF or Word document).");
        }
        if (file.getSize() > maxResumeBytes) {
            throw new BusinessException("Resumes must be smaller than " + (maxResumeBytes / 1024 / 1024) + " MB.");
        }
        String extension = extensionOf(file.getOriginalFilename());
        if (!RESUME_EXTENSIONS.contains(extension)) {
            throw new BusinessException("Resumes must be PDF, DOC or DOCX files.");
        }
        return store(file, "resumes", extension);
    }

    private String store(MultipartFile file, String folder, String extension) {
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        try {
            Path target = root.resolve(folder).resolve(filename).normalize();
            if (!target.startsWith(root)) {
                throw new BusinessException("Invalid file path.");
            }
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return folder + "/" + filename;
        } catch (IOException ex) {
            throw new BusinessException("We could not save your file. Please try again.");
        }
    }

    public Resource load(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new BusinessException("File not found.");
        }
        try {
            Path file = root.resolve(relativePath).normalize();
            if (!file.startsWith(root) || !Files.exists(file)) {
                throw new BusinessException("File not found.");
            }
            return new UrlResource(file.toUri());
        } catch (IOException ex) {
            throw new BusinessException("File not found.");
        }
    }

    public void delete(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return;
        }
        try {
            Path file = root.resolve(relativePath).normalize();
            if (file.startsWith(root)) {
                Files.deleteIfExists(file);
            }
        } catch (IOException ex) {
            log.warn("Could not delete file {}", relativePath, ex);
        }
    }

    private String extensionOf(String originalFilename) {
        if (originalFilename == null || !originalFilename.contains(".")) {
            return "";
        }
        return originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }
}
