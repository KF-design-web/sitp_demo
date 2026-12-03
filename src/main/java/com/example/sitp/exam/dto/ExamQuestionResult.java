package com.example.sitp.exam.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class ExamQuestionResult {

    private final Long questionId;

    private final String prompt;

    private final List<Long> selectedOptionIds;

    private final boolean correct;
}
