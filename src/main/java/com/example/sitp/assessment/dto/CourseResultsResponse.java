package com.example.sitp.assessment.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class CourseResultsResponse {

    private final Long courseId;

    private final String courseTitle;

    private final String trainerName;

    private final List<CourseResultResponse> learners;
}
