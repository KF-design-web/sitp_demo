package com.example.sitp.course.dto;

import com.example.sitp.course.model.Audience;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Schema(description = "Form fields a trainer posts to create one of their own courses.")
public class CreateCourseRequest {

    @Schema(description = "The course name shown on the noticeboard.")
    @NotBlank(message = "Title is required.")
    private String title;

    @Schema(description = "A short text about what the course teaches.")
    private String description;

    @Schema(description = "Free-text tags, comma-separated (e.g. \"git, branching, tutorial\").")
    private String labels;

    @Schema(description = "A cover image link for the course card.")
    private String thumbnailUrl;

    @Schema(description = "Who the course is for: INTERN (company interns) or OUTSIDER (pays per course).")
    @NotNull(message = "Target audience is required.")
    private Audience targetAudience;

    @Schema(description = "The course price (optional — an intern course can stay free).")
    @DecimalMin(value = "0.00", message = "Price must be zero or more.")
    private BigDecimal price;

    @Schema(description = "The category this course belongs to (a Boss-managed list).")
    private Long categoryId;

}
