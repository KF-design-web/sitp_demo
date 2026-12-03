package com.example.sitp.assessment.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class CourseResultResponse {

    private final Long courseId;

    private final String courseTitle;

    private final String courseStatus;

    private final String trainerName;

    private final Long learnerId;

    private final String learnerName;

    private final String learnerEmail;

    private final int chaptersTotal;

    private final int chaptersCompleted;

    private final boolean chaptersComplete;

    private final int quizCount;

    private final int gradedQuizCount;

    private final Double quizAveragePercent;

    private final boolean examExists;

    private final Long examId;

    private final Double examBestPercent;

    private final Boolean examPassed;

    private final int examAttemptsUsed;

    private final int examAttemptsMax;

    private final boolean extraAttemptGranted;

    private final Double finalGradePercent;

    private final boolean passed;

    private final boolean eligible;

    private final List<String> eligibilityReasons;

    private final List<QuizResultRow> quizzes;

    private final List<ExamAttemptRow> examAttempts;

    private final CertificateResultRow certificate;

    private final int quizWeightPercent;

    private final int examWeightPercent;

    private final int passGradePercent;

    private final int certificateThresholdPercent;

    private final LocalDateTime generatedAt;
}
