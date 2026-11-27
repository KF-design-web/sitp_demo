package com.example.sitp.access.repository;

import com.example.sitp.access.model.RedeemableCode;
import com.example.sitp.access.model.RedeemableCodeStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RedeemableCodeRepository extends JpaRepository<RedeemableCode, Long>,
        JpaSpecificationExecutor<RedeemableCode> {

    Optional<RedeemableCode> findByCode(String code);

    List<RedeemableCode> findByClaimantIdAndCourseIdAndStatus(
            Long claimantId, Long courseId, RedeemableCodeStatus status);

    List<RedeemableCode> findByClaimantIdAndStatus(
            Long claimantId, RedeemableCodeStatus status);

    List<RedeemableCode> findByCourseId(Long courseId);

    List<RedeemableCode> findByClaimantId(Long claimantId);

    long countByStatus(RedeemableCodeStatus status);

    long countByClaimantId(Long claimantId);

    long countByRevokedById(Long revokedById);

    long countByClaimantIsNotNull();

    long countByRedeemedAtAfter(LocalDateTime after);

    @Query("select count(distinct c.claimant.id) from RedeemableCode c "
            + "where c.course.trainer.id = :trainerId and c.claimant is not null")
    long countDistinctLearnersForTrainer(@Param("trainerId") Long trainerId);
}
