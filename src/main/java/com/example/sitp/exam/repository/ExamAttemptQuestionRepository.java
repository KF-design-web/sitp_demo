package com.example.sitp.exam.repository;

import com.example.sitp.exam.model.ExamAttemptQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamAttemptQuestionRepository extends JpaRepository<ExamAttemptQuestion, Long> {

    List<ExamAttemptQuestion> findByAttemptIdOrderByPositionAsc(Long attemptId);
}
