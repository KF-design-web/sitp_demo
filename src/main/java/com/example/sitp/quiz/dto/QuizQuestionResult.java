package com.example.sitp.quiz.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class QuizQuestionResult {

    private final Long questionId;

    private final String prompt;

    private final List<Long> selectedOptionIds;

    private final List<Long> correctOptionIds;

    private final boolean correct;
}
