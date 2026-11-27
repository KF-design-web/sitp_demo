package com.example.sitp.course.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "The form a Boss posts to move one course into a category (an empty id takes it out).")
public class AssignCategoryRequest {

    @Schema(description = "The category's number, or empty to leave the course uncategorised.")
    private Long categoryId;
}
