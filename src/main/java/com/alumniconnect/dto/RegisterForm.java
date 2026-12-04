package com.alumniconnect.dto;

import com.alumniconnect.entity.enums.Role;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterForm {

    @NotBlank(message = "Please enter your full name")
    @Size(min = 2, max = 120, message = "Name must be between 2 and 120 characters")
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email address")
    @Size(max = 160)
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 72, message = "Password must be at least 8 characters")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "Password must contain at least one letter and one number")
    private String password;

    @NotBlank(message = "Please confirm your password")
    private String confirmPassword;

    @NotNull(message = "Select a registration type")
    private Role role;

    @NotBlank(message = "Department is required")
    @Size(max = 120)
    private String department;

    @NotNull(message = "Graduation year is required")
    @Min(value = 1950, message = "Enter a valid graduation year")
    @Max(value = 2100, message = "Enter a valid graduation year")
    private Integer graduationYear;

    @Size(max = 60)
    private String enrollmentNumber;

    @Size(max = 120)
    private String alumniIdentification;

    @AssertTrue(message = "You must accept the terms and conditions")
    private boolean termsAccepted;
}
