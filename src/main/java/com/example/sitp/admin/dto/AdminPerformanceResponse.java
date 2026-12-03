package com.example.sitp.admin.dto;

import com.example.sitp.assessment.dto.AssessmentSettingsResponse;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class AdminPerformanceResponse {

    private final LocalDateTime generatedAt;

    private final AssessmentSettingsResponse assessment;

    private final List<StudentPerformance> students;

    private final List<TrainerPerformance> trainers;

    @Getter
    @Builder
    public static class StudentPerformance {
        private final Long id;
        private final String name;
        private final String email;
        private final String accountType;
        private final long courses;
        private final int completedChapters;
        private final int totalChapters;
        private final int progressPercent;
        private final long certificates;
        private final boolean chaptersComplete;
        private final Boolean testsPassed;
        private final Double grade;
        private final boolean eligibility;
        private final String eligibilityReason;
        private final boolean certificateIssued;
        private final boolean certificateEligible;
        private final String certificateStatus;
        private final LocalDateTime lastActivityAt;
        private final List<CourseResultSummary> results;
    }

    @Getter
    @Builder
    public static class CourseResultSummary {
        private final Long courseId;
        private final String courseTitle;
        private final String trainerName;
        private final int chaptersTotal;
        private final int chaptersCompleted;
        private final boolean chaptersComplete;
        private final Double quizAveragePercent;
        private final Double examBestPercent;
        private final Double finalGradePercent;
        private final boolean passed;
        private final boolean eligible;
        private final String eligibilityReason;
        private final boolean certificateIssued;
        private final String certificateSerial;
        private final boolean certificateOverride;
    }

    @Getter
    @Builder
    public static class TrainerPerformance {
        private final Long id;
        private final String name;
        private final String email;
        private final long courses;
        private final long approvedCourses;
        private final long learners;
        private final double averageRating;
        private final long ratingCount;
    }
}
