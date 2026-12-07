package com.example.sitp.rating.service;

import com.example.sitp.rating.dto.CourseRatingResponse;
import com.example.sitp.rating.dto.RateCourseRequest;

public interface CourseRatingService {

    CourseRatingResponse get(Long userId, Long courseId);
    CourseRatingResponse rate(Long userId, Long courseId, RateCourseRequest request);
}
