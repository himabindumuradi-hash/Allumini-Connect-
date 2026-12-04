package com.alumniconnect.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EducationForm {

    @NotBlank(message = "Institution is required")
    @Size(max = 160)
    private String institution;

    @Size(max = 160)
    private String degree;

    @Size(max = 160)
    private String fieldOfStudy;

    @Min(1950)
    @Max(2100)
    private Integer startYear;

    @Min(1950)
    @Max(2100)
    private Integer endYear;
}
