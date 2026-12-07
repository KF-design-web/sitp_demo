package com.example.sitp.payout.service.impl;

import com.example.sitp.payout.service.TrainerPayoutService;
import com.example.sitp.activity.model.ActivityAction;
import com.example.sitp.activity.model.ActivityTargetType;
import com.example.sitp.activity.service.ActivityLogger;
import com.example.sitp.payment.model.PaymentProof;
import com.example.sitp.payment.model.PaymentProofStatus;
import com.example.sitp.payment.repository.PaymentProofRepository;
import com.example.sitp.payout.dto.AdminTrainerPayoutResponse;
import com.example.sitp.payout.dto.TrainerPayoutCourseResponse;
import com.example.sitp.payout.dto.TrainerPayoutResponse;
import com.example.sitp.user.model.Role;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class TrainerPayoutServiceImpl implements TrainerPayoutService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final UserRepository userRepository;
    private final PaymentProofRepository paymentProofRepository;
    private final ActivityLogger activityLogger;

    public TrainerPayoutServiceImpl(UserRepository userRepository,
                                PaymentProofRepository paymentProofRepository,
                                ActivityLogger activityLogger) {
        this.userRepository = userRepository;
        this.paymentProofRepository = paymentProofRepository;
        this.activityLogger = activityLogger;
    }

    @Transactional(readOnly = true)
    public TrainerPayoutResponse forTrainer(Long trainerId) {
        User trainer = requireTrainer(trainerId);
        List<PaymentProof> proofs = paymentProofRepository
                .findByCourseTrainerIdAndStatusOrderByCreatedAtDesc(
                        trainerId, PaymentProofStatus.APPROVED);

        List<TrainerPayoutCourseResponse> rows = courseRows(trainer, proofs);
        BigDecimal gross = rows.stream()
                .map(TrainerPayoutCourseResponse::getGrossAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal trainerAmount = shareAmount(gross, trainer.getRevenueSharePercent());
        BigDecimal platformAmount = trainerAmount == null
                ? null
                : gross.subtract(trainerAmount).setScale(2, RoundingMode.HALF_UP);

        return TrainerPayoutResponse.builder()
                .trainerId(trainer.getId())
                .trainerName(displayName(trainer))
                .trainerEmail(trainer.getEmail())
                .sharePercent(scalePercent(trainer.getRevenueSharePercent()))
                .courses(rows.size())
                .sales(proofs.size())
                .grossAmount(gross)
                .trainerAmount(trainerAmount)
                .platformAmount(platformAmount)
                .lastPaymentAt(lastPaymentAt(proofs))
                .rows(rows)
                .build();
    }

    @Transactional(readOnly = true)
    public List<AdminTrainerPayoutResponse> adminRows() {
        Map<Long, List<PaymentProof>> byTrainer = paymentProofRepository
                .findByStatus(PaymentProofStatus.APPROVED).stream()
                .filter(proof -> proof.getCourse() != null
                        && proof.getCourse().getTrainer() != null)
                .collect(Collectors.groupingBy(
                        proof -> proof.getCourse().getTrainer().getId(),
                        LinkedHashMap::new,
                        Collectors.toList()));

        return userRepository.findByRole(Role.TRAINER).stream()
                .sorted(Comparator.comparing(this::displayName, String.CASE_INSENSITIVE_ORDER))
                .map(trainer -> adminRow(trainer,
                        byTrainer.getOrDefault(trainer.getId(), List.of())))
                .toList();
    }

    @Transactional
    public AdminTrainerPayoutResponse updateShare(Long trainerId, BigDecimal percent) {
        if (percent == null
                || percent.compareTo(BigDecimal.ZERO) < 0
                || percent.compareTo(HUNDRED) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Share percent must be between 0 and 100.");
        }

        User trainer = requireTrainer(trainerId);
        BigDecimal clean = percent.setScale(2, RoundingMode.HALF_UP);
        trainer.setRevenueSharePercent(clean);
        User saved = userRepository.save(trainer);

        activityLogger.record(ActivityAction.TRAINER_PAYOUT_UPDATED,
                ActivityTargetType.USER, saved.getId(), displayName(saved),
                "Revenue share set to " + clean.stripTrailingZeros().toPlainString() + "%");

        List<PaymentProof> proofs = paymentProofRepository
                .findByCourseTrainerIdAndStatusOrderByCreatedAtDesc(
                        saved.getId(), PaymentProofStatus.APPROVED);
        return adminRow(saved, proofs);
    }

    private AdminTrainerPayoutResponse adminRow(User trainer, List<PaymentProof> proofs) {
        BigDecimal gross = sum(proofs);
        BigDecimal trainerAmount = shareAmount(gross, trainer.getRevenueSharePercent());
        BigDecimal platformAmount = trainerAmount == null
                ? null
                : gross.subtract(trainerAmount).setScale(2, RoundingMode.HALF_UP);
        long courses = proofs.stream()
                .map(proof -> proof.getCourse().getId())
                .distinct()
                .count();

        return AdminTrainerPayoutResponse.builder()
                .trainerId(trainer.getId())
                .trainerName(displayName(trainer))
                .trainerEmail(trainer.getEmail())
                .courses(courses)
                .sales(proofs.size())
                .grossAmount(gross)
                .sharePercent(scalePercent(trainer.getRevenueSharePercent()))
                .trainerAmount(trainerAmount)
                .platformAmount(platformAmount)
                .lastPaymentAt(lastPaymentAt(proofs))
                .build();
    }

    private List<TrainerPayoutCourseResponse> courseRows(User trainer, List<PaymentProof> proofs) {
        Map<Long, List<PaymentProof>> byCourse = proofs.stream()
                .filter(proof -> proof.getCourse() != null)
                .collect(Collectors.groupingBy(
                        proof -> proof.getCourse().getId(),
                        LinkedHashMap::new,
                        Collectors.toList()));

        return byCourse.values().stream()
                .map(courseProofs -> {
                    PaymentProof first = courseProofs.get(0);
                    BigDecimal gross = sum(courseProofs);
                    BigDecimal trainerAmount = shareAmount(
                            gross, trainer.getRevenueSharePercent());
                    BigDecimal platformAmount = trainerAmount == null
                            ? null
                            : gross.subtract(trainerAmount)
                                    .setScale(2, RoundingMode.HALF_UP);
                    return TrainerPayoutCourseResponse.builder()
                            .courseId(first.getCourse().getId())
                            .courseTitle(first.getCourse().getTitle())
                            .sales(courseProofs.size())
                            .grossAmount(gross)
                            .sharePercent(scalePercent(trainer.getRevenueSharePercent()))
                            .trainerAmount(trainerAmount)
                            .platformAmount(platformAmount)
                            .lastPaymentAt(lastPaymentAt(courseProofs))
                            .build();
                })
                .sorted(Comparator.comparing(
                        TrainerPayoutCourseResponse::getCourseTitle,
                        String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private BigDecimal sum(List<PaymentProof> proofs) {
        return proofs.stream()
                .map(PaymentProof::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal shareAmount(BigDecimal gross, BigDecimal percent) {
        if (percent == null) {
            return null;
        }
        return gross.multiply(percent)
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal scalePercent(BigDecimal percent) {
        return percent == null ? null : percent.setScale(2, RoundingMode.HALF_UP);
    }

    private LocalDateTime lastPaymentAt(List<PaymentProof> proofs) {
        return proofs.stream()
                .map(proof -> proof.getDecidedAt() != null
                        ? proof.getDecidedAt()
                        : proof.getCreatedAt())
                .filter(Objects::nonNull)
                .max(LocalDateTime::compareTo)
                .orElse(null);
    }

    private User requireTrainer(Long trainerId) {
        return userRepository.findById(trainerId)
                .filter(user -> user.getRole() == Role.TRAINER)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Trainer not found."));
    }

    private String displayName(User user) {
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();
        return name.isEmpty() ? user.getUsername() : name;
    }
}
