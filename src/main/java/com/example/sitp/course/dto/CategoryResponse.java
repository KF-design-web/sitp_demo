package com.example.sitp.course.dto;

import com.example.sitp.course.model.Category;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "One category with the number of published courses it holds.")
public class CategoryResponse {

    @Schema(description = "The category's number.")
    private final Long id;

    @Schema(description = "The display name.")
    private final String name;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "The French display name, when the Boss supplied one.")
    private final String nameFr;

    @Schema(description = "The stable URL piece - never regenerated when the name is edited.")
    private final String slug;

    @Schema(description = "How many APPROVED courses sit in this category (drafts are not counted).")
    private final long courseCount;

    public static CategoryResponse fromEntity(Category category, long courseCount) {
        return CategoryResponse.builder()
                .id(category.getId())
                .name(category.getName())
                .nameFr(category.getNameFr())
                .slug(category.getSlug())
                .courseCount(courseCount)
                .build();
    }
}
