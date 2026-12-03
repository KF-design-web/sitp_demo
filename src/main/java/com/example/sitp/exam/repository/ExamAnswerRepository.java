package com.example.sitp.exam.repository;

import com.example.sitp.exam.model.ExamAnswer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ExamAnswerRepository extends JpaRepository<ExamAnswer, Long> {

    Optional<ExamAnswer> findByAttemptQuestionId(Long attemptQuestionId);
}
