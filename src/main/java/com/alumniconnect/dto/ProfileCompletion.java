package com.alumniconnect.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class ProfileCompletion {

    private final int percentage;
    private final List<String> completed;
    private final List<String> missing;
}
