package com.example.sitp.quiz.repository;

import com.example.sitp.quiz.model.QuizAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {

    List<QuizAttempt> findByUserIdAndQuizIdOrderBySubmittedAtDesc(Long userId, Long quizId);

    List<QuizAttempt> findByUserIdAndQuizChapterCourseIdOrderBySubmittedAtDesc(Long userId, Long courseId);

    long countByQuizId(Long quizId);

    long countByQuizIdAndPassedTrue(Long quizId);

    long countByUserId(Long userId);

    Optional<QuizAttempt> findFirstByUserIdAndQuizIdOrderByScorePercentDesc(Long userId, Long quizId);

    Optional<QuizAttempt> findFirstByUserIdAndQuizIdOrderBySubmittedAtAsc(Long userId, Long quizId);

    Optional<QuizAttempt> findFirstByUserIdAndQuizIdAndGradedTrueOrderBySubmittedAtDesc(
            Long userId, Long quizId);

    List<QuizAttempt> findByUserIdAndQuizIdOrderBySubmittedAtAsc(Long userId, Long quizId);
}
