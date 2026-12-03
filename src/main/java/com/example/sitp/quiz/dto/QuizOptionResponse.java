package com.example.sitp.quiz.dto;

import com.example.sitp.quiz.model.QuizOption;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class QuizOptionResponse {

    private final Long id;

    private final String text;

    private final Boolean correct;

    public static QuizOptionResponse from(QuizOption option, boolean revealAnswer) {
        return QuizOptionResponse.builder()
                .id(option.getId())
                .text(option.getText())
                .correct(revealAnswer ? option.isCorrect() : null)
                .build();
    }
}
