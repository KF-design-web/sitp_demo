package com.example.sitp.quiz.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class QuizResponse {

    private final Long id;

    private final Long chapterId;

    private final String title;

    private final Integer passPercent;

    private final List<QuizQuestionResponse> questions;

    private final Long attemptCount;

    private final Long passCount;
}
