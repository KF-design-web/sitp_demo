package com.example.sitp.course.dto;

import com.example.sitp.course.model.Audience;
import com.example.sitp.course.model.Chapter;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
@Schema(description = "One course's full detail: the catalog card's fields plus its chapters in teaching order. A protected answer - only a logged-in member receives it (the anonymous knock earns the rulebook's 401 first).")
public class CourseDetailResponse {

    @Schema(description = "The course's number (the same one the catalog card showed).")
    private final Long id;

    @Schema(description = "The course name.")
    private final String title;

    @Schema(description = "The full description (B3: never clamped on screens).")
    private final String description;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "The course's free-text tags, comma-separated.")
    private final String labels;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "The course cover image link.")
    private final String thumbnailUrl;

    @Schema(description = "Who the course is for: INTERN or OUTSIDER.")
    private final Audience targetAudience;

    @Schema(description = "The course price - the SAME gate rule as the catalog card (Phase B): only present for a logged-in viewer, and only when the course carries one.")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private final BigDecimal price;

    @Schema(description = "Whether THIS viewer may see prices - the display rule itself.")
    private final boolean priceVisible;

    @Schema(description = "Review state: PENDING (invisible in the catalog), APPROVED, or REJECTED.")
    private final CourseStatus status;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "The reviewer's reason when the course was rejected - shown to its trainer.")
    private final String reviewNote;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "The category this course sits in, when the Boss assigned one.")
    private final CategoryRef category;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "The trainer's number, so a course page can open their public profile.")
    private final Long trainerId;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "The trainer's display name.")
    private final String trainerName;

    @Schema(description = "The chapters, smallest position first - the teaching order IS the data (Phase A).")
    private final List<ChapterCard> chapters;

    public static CourseDetailResponse from(Course course, List<Chapter> chapters, boolean priceVisible) {
        return fromCards(course, chapters.stream().map(ChapterCard::fromEntity).toList(), priceVisible);
    }

    public static CourseDetailResponse fromCards(Course course, List<ChapterCard> chapters, boolean priceVisible) {
        return CourseDetailResponse.builder()
                .id(course.getId())
                .title(course.getTitle())
                .description(course.getDescription())
                .labels(course.getLabels())
                .thumbnailUrl(course.getThumbnailUrl())
                .targetAudience(course.getTargetAudience())
                .price(priceVisible ? course.getPrice() : null)
                .priceVisible(priceVisible)
                .status(course.effectiveStatus())
                .reviewNote(course.getReviewNote())
                .category(CategoryRef.from(course.getCategory()))
                .trainerId(course.getTrainer() == null ? null : course.getTrainer().getId())
                .trainerName(course.getTrainer() == null
                        ? null
                        : (course.getTrainer().getFirstName() + " " + course.getTrainer().getLastName()).trim())
                .chapters(chapters)
                .build();
    }
}
