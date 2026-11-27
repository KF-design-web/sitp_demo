package com.example.sitp.course.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "The only numbers the public landing may publish - each one read from the live database.")
public class PublicStatsResponse {

    @Schema(description = "Approved courses visible in the catalog.")
    private final long publishedCourses;

    @Schema(description = "Trainers who own at least one approved course.")
    private final long instructors;

    public static PublicStatsResponse of(long publishedCourses, long instructors) {
        return PublicStatsResponse.builder()
                .publishedCourses(publishedCourses)
                .instructors(instructors)
                .build();
    }
}
