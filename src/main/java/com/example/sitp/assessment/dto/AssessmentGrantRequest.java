package com.example.sitp.assessment.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AssessmentGrantRequest {

    private Long learnerId;

    private Long courseId;

    private String kind;

    private Long quizId;

    private Long examId;

    private String reason;
}
