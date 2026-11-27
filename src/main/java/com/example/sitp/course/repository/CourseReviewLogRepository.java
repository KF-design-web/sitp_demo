package com.example.sitp.course.repository;

import com.example.sitp.course.model.CourseReviewLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseReviewLogRepository extends JpaRepository<CourseReviewLog, Long> {

    List<CourseReviewLog> findAllByOrderByIdDesc();

    List<CourseReviewLog> findByCourseIdOrderByIdDesc(Long courseId);

    void deleteByCourseId(Long courseId);

    long countByReviewerId(Long reviewerId);

}
