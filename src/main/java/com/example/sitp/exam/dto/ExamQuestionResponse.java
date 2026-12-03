package com.example.sitp.exam.dto;

import com.example.sitp.exam.model.ExamQuestion;
import com.example.sitp.quiz.model.QuestionType;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class ExamQuestionResponse {

    private final Long id;

    private final String prompt;

    private final QuestionType type;

    private final int position;

    private final List<ExamOptionResponse> options;

    public static ExamQuestionResponse from(ExamQuestion question,
                                            List<ExamOptionResponse> options) {
        return ExamQuestionResponse.builder()
                .id(question.getId())
                .prompt(question.getPrompt())
                .type(question.getType())
                .position(question.getPosition())
                .options(options)
                .build();
    }
}
