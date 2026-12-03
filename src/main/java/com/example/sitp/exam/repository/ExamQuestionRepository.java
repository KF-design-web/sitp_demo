package com.example.sitp.exam.repository;

import com.example.sitp.exam.model.ExamQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ExamQuestionRepository extends JpaRepository<ExamQuestion, Long> {

    List<ExamQuestion> findByExamIdOrderByPositionAsc(Long examId);

    long countByExamId(Long examId);

    @Modifying
    @Query("delete from ExamQuestion q where q.exam.id = :examId")
    void deleteByExamId(@Param("examId") Long examId);
}
