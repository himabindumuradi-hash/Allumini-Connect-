package com.alumniconnect.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Getter
@Setter
public class EventForm {

    @NotBlank(message = "Event title is required")
    @Size(max = 180)
    private String title;

    @NotBlank(message = "Event description is required")
    @Size(max = 4000)
    private String description;

    @NotNull(message = "Event date is required")
    @Future(message = "Event date must be in the future")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime eventDate;

    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime endDate;

    @NotBlank(message = "Venue is required")
    @Size(max = 180)
    private String location;

    @Size(max = 60)
    private String category;

    @Min(value = 1, message = "Capacity must be at least 1")
    @Max(value = 100000)
    private Integer capacity;
}
