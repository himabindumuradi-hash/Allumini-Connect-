package com.alumniconnect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CommentForm {

    @NotBlank(message = "Comment cannot be empty")
    @Size(max = 1000, message = "Comments are limited to 1000 characters")
    private String content;
}
