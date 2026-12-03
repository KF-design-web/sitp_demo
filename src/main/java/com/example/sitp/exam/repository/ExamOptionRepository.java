package com.example.sitp.exam.repository;

import com.example.sitp.exam.model.ExamOption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ExamOptionRepository extends JpaRepository<ExamOption, Long> {

    List<ExamOption> findByQuestionIdOrderByPositionAsc(Long questionId);

    @Modifying
    @Query("delete from ExamOption o where o.question.exam.id = :examId")
    void deleteByExamId(@Param("examId") Long examId);
}
