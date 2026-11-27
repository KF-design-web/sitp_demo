package com.example.sitp.course.dto;

import com.example.sitp.course.model.Category;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "The category a course sits in: its stable URL piece and both display names.")
public class CategoryRef {

    @Schema(description = "The category's number.")
    private final Long id;

    @Schema(description = "The display name.")
    private final String name;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "The French display name, when one was supplied.")
    private final String nameFr;

    @Schema(description = "The stable URL piece.")
    private final String slug;

    public static CategoryRef from(Category category) {
        if (category == null) {
            return null;
        }
        return CategoryRef.builder()
                .id(category.getId())
                .name(category.getName())
                .nameFr(category.getNameFr())
                .slug(category.getSlug())
                .build();
    }
}
