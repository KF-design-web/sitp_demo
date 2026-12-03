package com.example.sitp.quiz.repository;

import com.example.sitp.quiz.model.QuizOption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface QuizOptionRepository extends JpaRepository<QuizOption, Long> {

    List<QuizOption> findByQuestionIdOrderByPositionAsc(Long questionId);

    @Modifying
    @Query("delete from QuizOption o where o.question.quiz.id = :quizId")
    void deleteByQuizId(@Param("quizId") Long quizId);
}
