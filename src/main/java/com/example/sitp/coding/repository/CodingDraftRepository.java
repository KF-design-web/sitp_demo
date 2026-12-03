package com.example.sitp.coding.repository;

import com.example.sitp.coding.model.CodingDraft;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CodingDraftRepository extends JpaRepository<CodingDraft, Long> {

    Optional<CodingDraft> findByExerciseIdAndLearnerId(Long exerciseId, Long learnerId);

    void deleteByExerciseId(Long exerciseId);
}
