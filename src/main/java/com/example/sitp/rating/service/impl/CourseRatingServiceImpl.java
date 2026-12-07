package com.example.sitp.rating.service.impl;

import com.example.sitp.rating.service.CourseRatingService;
import com.example.sitp.common.NoAccessGrantedException;
import com.example.sitp.course.CourseAccessGuard;
import com.example.sitp.course.exception.CourseNotFoundException;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.rating.dto.CourseRatingResponse;
import com.example.sitp.rating.dto.RateCourseRequest;
import com.example.sitp.rating.model.CourseRating;
import com.example.sitp.rating.repository.CourseRatingRepository;
import com.example.sitp.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class CourseRatingServiceImpl implements CourseRatingService {

    private static final int MAX_COMMENT = 1000;

    private final CourseRatingRepository ratingRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final CourseAccessGuard guard;

    public CourseRatingServiceImpl(CourseRatingRepository ratingRepository,
                               CourseRepository courseRepository,
                               UserRepository userRepository,
                               CourseAccessGuard guard) {
        this.ratingRepository = ratingRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.guard = guard;
    }

    @Transactional(readOnly = true)
    public CourseRatingResponse get(Long userId, Long courseId) {
        requireOpenCourse(courseId);
        requireAccess(userId, courseId);
        CourseRating mine = ratingRepository.findByUserIdAndCourseId(userId, courseId).orElse(null);
        return response(courseId, mine);
    }

    @Transactional
    public CourseRatingResponse rate(Long userId, Long courseId, RateCourseRequest request) {
        requireOpenCourse(courseId);
        requireAccess(userId, courseId);

        Integer stars = request.getStars();
        if (stars == null || stars < 1 || stars > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Choose a rating from 1 to 5 stars.");
        }

        String comment = request.getComment() == null ? "" : request.getComment().trim();
        if (comment.length() > MAX_COMMENT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Keep the comment under " + MAX_COMMENT + " characters.");
        }

        LocalDateTime now = LocalDateTime.now();
        CourseRating rating = ratingRepository.findByUserIdAndCourseId(userId, courseId)
                .orElseGet(() -> CourseRating.builder()
                        .user(userRepository.getReferenceById(userId))
                        .course(courseRepository.getReferenceById(courseId))
                        .createdAt(now)
                        .build());
        rating.setStars(stars);
        rating.setComment(comment.isEmpty() ? null : comment);
        rating.setUpdatedAt(now);

        return response(courseId, ratingRepository.save(rating));
    }

    private void requireOpenCourse(Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(CourseNotFoundException::new);
        if (course.effectiveStatus() != CourseStatus.APPROVED) {
            throw new CourseNotFoundException();
        }
    }

    private void requireAccess(Long userId, Long courseId) {
        if (!guard.canAccess(userId, courseId)) {
            throw new NoAccessGrantedException();
        }
    }

    private CourseRatingResponse response(Long courseId, CourseRating mine) {
        double average = ratingRepository.averageByCourseId(courseId);
        long count = ratingRepository.countByCourseId(courseId);
        double rounded = Math.round(average * 10.0) / 10.0;
        return CourseRatingResponse.from(courseId, rounded, count, mine);
    }
}
