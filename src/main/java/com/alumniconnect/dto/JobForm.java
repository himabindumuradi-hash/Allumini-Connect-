package com.alumniconnect.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Getter
@Setter
public class JobForm {

    @NotBlank(message = "Job title is required")
    @Size(max = 160)
    private String jobTitle;

    @NotBlank(message = "Company is required")
    @Size(max = 160)
    private String company;

    @NotBlank(message = "Location is required")
    @Size(max = 160)
    private String location;

    @NotBlank(message = "Job description is required")
    @Size(max = 5000)
    private String jobDescription;

    @Size(max = 3000)
    private String eligibility;

    @Size(max = 40)
    private String employmentType;

    @Size(max = 80)
    private String salaryRange;

    @NotNull(message = "Application deadline is required")
    @Future(message = "Deadline must be in the future")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate applicationDeadline;
}
