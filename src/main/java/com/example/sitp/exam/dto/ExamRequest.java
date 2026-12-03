package com.example.sitp.exam.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class ExamRequest {

    private String title;

    private Integer questionCount;

    private Integer passPercent;

    private Integer timeLimitMinutes;

    private Integer maxAttempts;

    private Integer cooldownDays;

    private Boolean randomise;

    private List<ExamQuestionRequest> questions = new ArrayList<>();
}
