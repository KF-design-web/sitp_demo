package com.example.sitp.course.dto;

import com.example.sitp.course.model.Audience;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.user.model.User;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class CourseReviewResponse {

    private final Long id;
    private final String title;
    private final String description;
    private final String labels;
    private final String thumbnailUrl;
    private final Audience targetAudience;
    private final BigDecimal price;
    private final CourseStatus status;
    private final String reviewNote;
    private final LocalDateTime reviewedAt;
    private final String reviewedBy;
    private final Long trainerId;
    private final String trainerName;
    private final CategoryRef category;

    public static CourseReviewResponse fromEntity(Course course) {
        return fromEntity(course, null);
    }

    public static CourseReviewResponse fromEntity(Course course, String reviewedBy) {
        User trainer = course.getTrainer();
        String trainerName = null;
        if (trainer != null) {
            trainerName = (trainer.getFirstName() + " " + trainer.getLastName()).trim();
        }
        return CourseReviewResponse.builder()
                .id(course.getId())
                .title(course.getTitle())
                .description(course.getDescription())
                .labels(course.getLabels())
                .thumbnailUrl(course.getThumbnailUrl())
                .targetAudience(course.getTargetAudience())
                .price(course.getPrice())
                .status(course.effectiveStatus())
                .reviewNote(course.getReviewNote())
                .reviewedAt(course.getReviewedAt())
                .reviewedBy(reviewedBy)
                .trainerId(trainer == null ? null : trainer.getId())
                .trainerName(trainerName)
                .category(CategoryRef.from(course.getCategory()))
                .build();
    }
}
