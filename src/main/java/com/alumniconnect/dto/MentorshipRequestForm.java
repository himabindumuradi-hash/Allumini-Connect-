package com.alumniconnect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MentorshipRequestForm {

    @NotBlank(message = "Tell the mentor how they can help")
    @Size(min = 20, max = 1200, message = "Message must be between 20 and 1200 characters")
    private String message;
}
