package com.alumniconnect.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StudentProfileForm {

    @NotBlank(message = "Department is required")
    @Size(max = 120)
    private String department;

    @NotNull(message = "Graduation year is required")
    @Min(1950)
    @Max(2100)
    private Integer graduationYear;

    @Size(max = 60)
    private String enrollmentNumber;

    @Size(max = 500, message = "Keep your skills list under 500 characters")
    private String skills;

    @Size(max = 2000, message = "Bio must be under 2000 characters")
    private String bio;

    @Size(max = 255)
    private String careerInterests;

    @Pattern(regexp = "^$|^[0-9+\\-() ]{6,20}$", message = "Enter a valid phone number")
    private String phone;

    @Pattern(regexp = "^$|^(https?://).+$", message = "LinkedIn URL must start with http:// or https://")
    @Size(max = 255)
    private String linkedinUrl;

    @Size(max = 120)
    private String location;

    @Size(max = 2000)
    private String education;
}
