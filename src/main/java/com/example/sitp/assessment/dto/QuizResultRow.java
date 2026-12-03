package com.example.sitp.assessment.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class QuizResultRow {

    private final Long chapterId;

    private final String chapterTitle;

    private final int chapterPosition;

    private final Long quizId;

    private final String quizTitle;

    private final int passPercent;

    private final int questionCount;

    private final Integer gradedScorePercent;

    private final Boolean gradedPassed;

    private final Long gradedAttemptId;

    private final LocalDateTime gradedAt;

    private final Integer practiceBestPercent;

    private final int attemptCount;

    private final boolean grantedRetakeAvailable;
}
