package com.alumniconnect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PostForm {

    @NotBlank(message = "Write something before posting")
    @Size(max = 3000, message = "Posts are limited to 3000 characters")
    private String content;
}
