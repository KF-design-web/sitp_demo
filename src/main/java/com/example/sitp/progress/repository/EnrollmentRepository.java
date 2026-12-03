package com.example.sitp.progress.repository;

import com.example.sitp.progress.model.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    Optional<Enrollment> findByUserIdAndCourseId(Long userId, Long courseId);

    List<Enrollment> findByUserId(Long userId);

    List<Enrollment> findByCourseId(Long courseId);

    @Query("select count(distinct e.user.id) from Enrollment e where e.course.trainer.id = :trainerId")
    long countDistinctLearnersForTrainer(@Param("trainerId") Long trainerId);

    void deleteByCourseId(Long courseId);
}
