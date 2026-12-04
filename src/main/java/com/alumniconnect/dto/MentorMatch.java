package com.alumniconnect.dto;

import com.alumniconnect.entity.AlumniProfile;
import com.alumniconnect.entity.User;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class MentorMatch {

    private final User alumni;
    private final AlumniProfile profile;
    private final int score;
    private final List<String> reasons;
}
