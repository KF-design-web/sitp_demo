package com.example.sitp.quiz.dto;

import com.example.sitp.quiz.model.QuestionType;
import com.example.sitp.quiz.model.QuizQuestion;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class QuizQuestionResponse {

    private final Long id;

    private final String prompt;

    private final QuestionType type;

    private final Integer position;

    private final List<QuizOptionResponse> options;

    public static QuizQuestionResponse from(QuizQuestion question,
                                            List<QuizOptionResponse> options) {
        return QuizQuestionResponse.builder()
                .id(question.getId())
                .prompt(question.getPrompt())
                .type(question.getType())
                .position(question.getPosition())
                .options(options)
                .build();
    }
}
