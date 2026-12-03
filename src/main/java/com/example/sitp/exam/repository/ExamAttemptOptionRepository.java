package com.example.sitp.exam.repository;

import com.example.sitp.exam.model.ExamAttemptOption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamAttemptOptionRepository extends JpaRepository<ExamAttemptOption, Long> {

    List<ExamAttemptOption> findByAttemptQuestionIdOrderByPositionAsc(Long attemptQuestionId);
}
