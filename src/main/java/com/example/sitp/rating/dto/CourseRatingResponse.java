package com.example.sitp.rating.dto;

import com.example.sitp.rating.model.CourseRating;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CourseRatingResponse {

    private final Long courseId;

    private final double average;

    private final long count;

    private final Integer myStars;

    private final String myComment;

    public static CourseRatingResponse from(Long courseId, double average, long count, CourseRating mine) {
        return CourseRatingResponse.builder()
                .courseId(courseId)
                .average(average)
                .count(count)
                .myStars(mine == null ? null : mine.getStars())
                .myComment(mine == null ? null : mine.getComment())
                .build();
    }
}
