package com.example.sitp.coding.dto;

import com.example.sitp.coding.model.CodingExercise;
import com.example.sitp.coding.model.CodingLanguage;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class CodingExerciseResponse {

    private final Long id;

    private final String targetType;

    private final Long chapterId;

    private final Long quizId;

    private final String title;

    private final String prompt;

    private final CodingLanguage language;

    private final String starterCode;

    private final String expectedOutput;

    private final String solutionCode;

    private final LocalDateTime createdAt;

    private final LocalDateTime updatedAt;

    public static CodingExerciseResponse from(CodingExercise exercise, boolean trainer) {
        boolean onQuiz = exercise.getQuiz() != null;
        Long chapterId = onQuiz
                ? exercise.getQuiz().getChapter().getId()
                : exercise.getChapter().getId();

        return CodingExerciseResponse.builder()
                .id(exercise.getId())
                .targetType(onQuiz ? "QUIZ" : "CHAPTER")
                .chapterId(chapterId)
                .quizId(onQuiz ? exercise.getQuiz().getId() : null)
                .title(exercise.getTitle())
                .prompt(exercise.getPrompt())
                .language(exercise.getLanguage())
                .starterCode(exercise.getStarterCode())
                .expectedOutput(exercise.getExpectedOutput())
                .solutionCode(trainer ? exercise.getSolutionCode() : null)
                .createdAt(exercise.getCreatedAt())
                .updatedAt(exercise.getUpdatedAt())
                .build();
    }
}
