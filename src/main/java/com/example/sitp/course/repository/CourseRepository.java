package com.example.sitp.course.repository;

import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface CourseRepository extends JpaRepository<Course, Long> {

    List<Course> findByTrainerId(Long trainerId);

    List<Course> findByTrainerIdAndId(Long trainerId, Long courseId);

    List<Course> findByStatusOrderByIdAsc(CourseStatus status);

    List<Course> findAllByOrderByIdDesc();

    long countByStatus(CourseStatus status);

    long countByTrainerId(Long trainerId);

    long countByTrainerIdAndStatus(Long trainerId, CourseStatus status);

    long countByCategoryIsNull();

    long countByCategoryId(Long categoryId);

    long countByCategoryIdAndStatus(Long categoryId, CourseStatus status);

    List<Course> findByCategoryIdAndStatusOrderByIdAsc(Long categoryId, CourseStatus status);

    @Query("select count(distinct c.trainer.id) from Course c where c.status = :status")
    long countDistinctTrainersByStatus(@Param("status") CourseStatus status);

    @Modifying(clearAutomatically = true)
    @Query("update Course c set c.reviewedAt = :stamp "
            + "where c.reviewedAt is null and c.status in :statuses")
    int stampReviewedAt(@Param("stamp") LocalDateTime stamp,
                        @Param("statuses") Collection<CourseStatus> statuses);

}
