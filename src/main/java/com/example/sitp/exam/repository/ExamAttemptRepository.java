package com.example.sitp.exam.repository;

import com.example.sitp.exam.model.ExamAttempt;
import com.example.sitp.exam.model.ExamAttemptStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, Long> {

    List<ExamAttempt> findByExamIdAndUserIdOrderByAttemptNumberAsc(Long examId, Long userId);

    List<ExamAttempt> findByExamIdAndUserIdAndStatusOrderByAttemptNumberAsc(
            Long examId, Long userId, ExamAttemptStatus status);

    Optional<ExamAttempt> findByIdAndUserId(Long id, Long userId);

    long countByExamId(Long examId);

    long countByExamIdAndPassedTrue(Long examId);
}
