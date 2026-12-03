package com.example.sitp.quiz.repository;

import com.example.sitp.quiz.model.QuizQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface QuizQuestionRepository extends JpaRepository<QuizQuestion, Long> {

    List<QuizQuestion> findByQuizIdOrderByPositionAsc(Long quizId);

    @Query("select q from QuizQuestion q where q.quiz.chapter.course.id = :courseId order by q.quiz.chapter.position asc, q.position asc")
    List<QuizQuestion> findBankByCourseId(@Param("courseId") Long courseId);

    long countByQuizChapterCourseId(Long courseId);

    @Modifying
    @Query("delete from QuizQuestion q where q.quiz.id = :quizId")
    void deleteByQuizId(@Param("quizId") Long quizId);
}
