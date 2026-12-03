package com.example.sitp.assessment.repository;

import com.example.sitp.assessment.model.AssessmentGrant;
import com.example.sitp.assessment.model.AssessmentGrantKind;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AssessmentGrantRepository extends JpaRepository<AssessmentGrant, Long> {

    Optional<AssessmentGrant> findFirstByLearnerIdAndQuizIdAndKindAndConsumedAtIsNullOrderByGrantedAtAsc(
            Long learnerId, Long quizId, AssessmentGrantKind kind);

    Optional<AssessmentGrant> findFirstByLearnerIdAndExamIdAndKindAndConsumedAtIsNullOrderByGrantedAtAsc(
            Long learnerId, Long examId, AssessmentGrantKind kind);

    List<AssessmentGrant> findByLearnerIdAndCourseIdOrderByGrantedAtDesc(Long learnerId, Long courseId);

    long countByLearnerIdAndQuizIdAndKindAndConsumedAtIsNull(
            Long learnerId, Long quizId, AssessmentGrantKind kind);

    long countByLearnerIdAndExamIdAndKindAndConsumedAtIsNull(
            Long learnerId, Long examId, AssessmentGrantKind kind);

    long countByLearnerId(Long learnerId);

    long countByGrantedById(Long grantedById);

    void deleteByCourseId(Long courseId);

    void deleteByLearnerId(Long learnerId);
}
