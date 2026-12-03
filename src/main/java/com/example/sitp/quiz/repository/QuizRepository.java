package com.example.sitp.quiz.repository;

import com.example.sitp.quiz.model.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuizRepository extends JpaRepository<Quiz, Long> {

    Optional<Quiz> findByChapterId(Long chapterId);

    void deleteByChapterId(Long chapterId);
}
