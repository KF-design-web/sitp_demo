package com.example.sitp.rating.repository;

import com.example.sitp.rating.model.CourseRating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CourseRatingRepository extends JpaRepository<CourseRating, Long> {

    Optional<CourseRating> findByUserIdAndCourseId(Long userId, Long courseId);

    long countByCourseId(Long courseId);

    long countByUserId(Long userId);

    @Query("select coalesce(avg(r.stars), 0) from CourseRating r where r.course.id = :courseId")
    double averageByCourseId(@Param("courseId") Long courseId);

    @Query("select coalesce(avg(r.stars), 0) from CourseRating r where r.course.trainer.id = :trainerId")
    double averageByTrainerId(@Param("trainerId") Long trainerId);

    @Query("select count(r) from CourseRating r where r.course.trainer.id = :trainerId")
    long countByTrainerId(@Param("trainerId") Long trainerId);

    void deleteByCourseId(Long courseId);
}
