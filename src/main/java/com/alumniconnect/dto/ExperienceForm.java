package com.alumniconnect.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ExperienceForm {

    @NotBlank(message = "Company is required")
    @Size(max = 160)
    private String company;

    @NotBlank(message = "Job title is required")
    @Size(max = 160)
    private String jobTitle;

    @Min(1950)
    @Max(2100)
    private Integer startYear;

    @Min(1950)
    @Max(2100)
    private Integer endYear;

    private boolean current;

    @Size(max = 1000)
    private String description;
}
