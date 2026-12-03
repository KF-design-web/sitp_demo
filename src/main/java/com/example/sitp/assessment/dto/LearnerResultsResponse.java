package com.example.sitp.assessment.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class LearnerResultsResponse {

    private final Long learnerId;

    private final String learnerName;

    private final String learnerEmail;

    private final String accountType;

    private final List<CourseResultResponse> results;
}
