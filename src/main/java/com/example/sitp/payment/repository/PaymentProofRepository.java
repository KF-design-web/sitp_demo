package com.example.sitp.payment.repository;

import com.example.sitp.payment.model.PaymentProof;
import com.example.sitp.payment.model.PaymentProofStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface PaymentProofRepository extends JpaRepository<PaymentProof, Long> {

    List<PaymentProof> findByStatus(PaymentProofStatus status);

    List<PaymentProof> findAllByOrderByCreatedAtDesc();

    List<PaymentProof> findByUploaderId(Long uploaderId);

    long countByUploaderId(Long uploaderId);

    long countByDecidedById(Long decidedById);

    List<PaymentProof> findByCourseTrainerIdOrderByCreatedAtDesc(Long trainerId);

    List<PaymentProof> findByCourseTrainerIdAndStatusOrderByCreatedAtDesc(
            Long trainerId, PaymentProofStatus status);

    boolean existsByUploaderIdAndCourseIdAndStatus(
            Long uploaderId, Long courseId, PaymentProofStatus status);

    boolean existsByCourseId(Long courseId);

    long countByStatus(PaymentProofStatus status);

    @Query("select coalesce(sum(p.amount), 0) from PaymentProof p where p.status = :status")
    BigDecimal sumAmountByStatus(@Param("status") PaymentProofStatus status);

    @Query("select coalesce(sum(p.amount), 0) from PaymentProof p "
            + "where p.status = :status and p.decidedAt >= :from")
    BigDecimal sumAmountByStatusSince(@Param("status") PaymentProofStatus status,
                                      @Param("from") LocalDateTime from);

    @Query("select p.paymentMethod, count(p), coalesce(sum(p.amount), 0) from PaymentProof p "
            + "where p.status = :status group by p.paymentMethod order by sum(p.amount) desc")
    List<Object[]> totalsByMethod(@Param("status") PaymentProofStatus status);

    @Query("select coalesce(sum(p.amount), 0) from PaymentProof p "
            + "where p.course.trainer.id = :trainerId and p.status = :status")
    BigDecimal sumAmountForTrainer(@Param("trainerId") Long trainerId,
                                   @Param("status") PaymentProofStatus status);
}
