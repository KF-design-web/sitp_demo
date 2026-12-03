package com.example.sitp.coding.repository;

import com.example.sitp.coding.model.CodingExercise;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CodingExerciseRepository extends JpaRepository<CodingExercise, Long> {

    Optional<CodingExercise> findByChapterId(Long chapterId);

    Optional<CodingExercise> findByQuizId(Long quizId);
}
