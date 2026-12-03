package com.example.sitp.assessment.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "assessment_settings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssessmentSettings {

    public static final long SINGLETON_ID = 1L;

    @Id
    private Long id;

    @Column(name = "quiz_weight_percent", nullable = false)
    private int quizWeightPercent;

    @Column(name = "exam_weight_percent", nullable = false)
    private int examWeightPercent;

    @Column(name = "pass_grade_percent", nullable = false)
    private int passGradePercent;

    @Column(name = "exam_pass_percent", nullable = false)
    private int examPassPercent;

    @Column(name = "exam_question_count", nullable = false)
    private int examQuestionCount;

    @Column(name = "exam_max_attempts", nullable = false)
    private int examMaxAttempts;

    @Column(name = "exam_cooldown_days", nullable = false)
    private int examCooldownDays;

    @Column(name = "exam_time_limit_minutes", nullable = false)
    private int examTimeLimitMinutes;

    @Column(name = "certificate_threshold_percent", nullable = false)
    private int certificateThresholdPercent;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "updated_by_name", length = 160)
    private String updatedByName;

    public static AssessmentSettings defaults() {
        LocalDateTime now = LocalDateTime.now();
        return AssessmentSettings.builder()
                .id(SINGLETON_ID)
                .quizWeightPercent(40)
                .examWeightPercent(60)
                .passGradePercent(70)
                .examPassPercent(70)
                .examQuestionCount(30)
                .examMaxAttempts(2)
                .examCooldownDays(7)
                .examTimeLimitMinutes(60)
                .certificateThresholdPercent(70)
                .updatedAt(now)
                .build();
    }
}
