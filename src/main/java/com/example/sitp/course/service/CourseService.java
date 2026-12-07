package com.example.sitp.course.service;

import com.example.sitp.course.dto.ChapterRequest;
import com.example.sitp.course.dto.ChapterResponse;
import com.example.sitp.course.dto.CourseDetailResponse;
import com.example.sitp.course.dto.CourseResponse;
import com.example.sitp.course.dto.CourseReviewResponse;
import com.example.sitp.course.dto.CreateCourseRequest;
import com.example.sitp.course.dto.MyCourseResponse;
import com.example.sitp.course.dto.UpdateCourseRequest;
import com.example.sitp.course.model.Chapter;
import com.example.sitp.course.model.Course;
import java.time.LocalDateTime;
import java.util.List;

public interface CourseService {

    LocalDateTime LEGACY_REVIEW_STAMP = LocalDateTime.of(2026, 11, 23, 0, 0);

    List<CourseResponse> getAll();
    CourseDetailResponse getById(Long courseId);
    List<MyCourseResponse> myCourses(Long userId);
    CourseResponse createCourse(CreateCourseRequest request, Long trainerId);
    List<CourseResponse> getMyCourses(Long trainerId);
    Course getCourseForTrainer(Long courseId, Long trainerId);
    CourseResponse updateCourse(Long courseId, Long trainerId, UpdateCourseRequest request);
    void deleteCourse(Long courseId, Long trainerId);
    CourseResponse submitForReview(Long courseId, Long trainerId);
    List<CourseReviewResponse> pendingReview();
    List<CourseReviewResponse> reviewHistory();
    int backfillLegacyReviewedAt();
    CourseReviewResponse approveCourse(Long courseId, Long reviewerId);
    CourseReviewResponse rejectCourse(Long courseId, Long reviewerId, String reason);
    void markForReview(Course course);
    CourseDetailResponse getTrainerCourseDetail(Long courseId, Long trainerId);
    ChapterResponse createChapter(Long courseId, Long trainerId, ChapterRequest request);
    ChapterResponse updateChapter(Long chapterId, Long trainerId, ChapterRequest request);
    void deleteChapter(Long chapterId, Long trainerId);
    Chapter chapterForTrainer(Long chapterId, Long trainerId);
}
