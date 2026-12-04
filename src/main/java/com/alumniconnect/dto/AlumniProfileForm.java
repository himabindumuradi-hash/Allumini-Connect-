package com.alumniconnect.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AlumniProfileForm {

    @NotBlank(message = "Department is required")
    @Size(max = 120)
    private String department;

    @NotNull(message = "Graduation year is required")
    @Min(1950)
    @Max(2100)
    private Integer graduationYear;

    @NotBlank(message = "Current company is required")
    @Size(max = 160)
    private String currentCompany;

    @NotBlank(message = "Job title is required")
    @Size(max = 160)
    private String jobTitle;

    @Min(value = 0, message = "Experience cannot be negative")
    @Max(value = 60, message = "Enter a valid experience value")
    private Integer experienceYears;

    @Size(max = 500)
    private String skills;

    @Size(max = 2000)
    private String bio;

    @Pattern(regexp = "^$|^[0-9+\\-() ]{6,20}$", message = "Enter a valid phone number")
    private String phone;

    @Pattern(regexp = "^$|^(https?://).+$", message = "LinkedIn URL must start with http:// or https://")
    @Size(max = 255)
    private String linkedinUrl;

    @Size(max = 120)
    private String location;

    @Size(max = 2000)
    private String education;

    private boolean mentoringAvailable;

    @Size(max = 255)
    private String mentorshipAreas;
}
