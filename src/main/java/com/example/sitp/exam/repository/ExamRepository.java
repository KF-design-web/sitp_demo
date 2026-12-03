package com.example.sitp.exam.repository;

import com.example.sitp.exam.model.Exam;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ExamRepository extends JpaRepository<Exam, Long> {

    Optional<Exam> findByCourseId(Long courseId);

    void deleteByCourseId(Long courseId);
}
