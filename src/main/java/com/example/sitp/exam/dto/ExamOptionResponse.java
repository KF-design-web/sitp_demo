package com.example.sitp.exam.dto;

import com.example.sitp.exam.model.ExamOption;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ExamOptionResponse {

    private final Long id;

    private final String text;

    private final Boolean correct;

    private final int position;

    public static ExamOptionResponse from(ExamOption option, boolean revealAnswer) {
        return ExamOptionResponse.builder()
                .id(option.getId())
                .text(option.getText())
                .correct(revealAnswer ? option.isCorrect() : null)
                .position(option.getPosition())
                .build();
    }
}
