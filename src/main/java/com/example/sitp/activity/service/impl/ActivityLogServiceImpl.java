package com.example.sitp.activity.service.impl;

import com.example.sitp.activity.service.ActivityLogService;
import com.example.sitp.access.model.RedeemableCode;
import com.example.sitp.access.repository.RedeemableCodeRepository;
import com.example.sitp.activity.dto.ActivityPageResponse;
import com.example.sitp.activity.dto.ActivityResponse;
import com.example.sitp.activity.model.ActivityLog;
import com.example.sitp.activity.repository.ActivityLogRepository;
import com.example.sitp.course.model.CourseReviewLog;
import com.example.sitp.course.repository.CourseReviewLogRepository;
import com.example.sitp.payment.model.PaymentProof;
import com.example.sitp.payment.model.PaymentProofStatus;
import com.example.sitp.payment.repository.PaymentProofRepository;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
public class ActivityLogServiceImpl implements ActivityLogService {

    private static final int EARLIER_LIMIT = 50;

    private final ActivityLogRepository activityLogRepository;
    private final CourseReviewLogRepository reviewLogRepository;
    private final PaymentProofRepository paymentProofRepository;
    private final RedeemableCodeRepository codeRepository;
    private final UserRepository userRepository;

    public ActivityLogServiceImpl(ActivityLogRepository activityLogRepository,
                              CourseReviewLogRepository reviewLogRepository,
                              PaymentProofRepository paymentProofRepository,
                              RedeemableCodeRepository codeRepository,
                              UserRepository userRepository) {
        this.activityLogRepository = activityLogRepository;
        this.reviewLogRepository = reviewLogRepository;
        this.paymentProofRepository = paymentProofRepository;
        this.codeRepository = codeRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> recent(int limit) {
        List<ActivityResponse> merged = new ArrayList<>();
        activityLogRepository.findTop20ByOrderByCreatedAtDesc().stream()
                .map(ActivityResponse::recorded)
                .forEach(merged::add);
        merged.addAll(earlier());

        return merged.stream()
                .filter(item -> item.createdAt() != null)
                .sorted(Comparator.comparing(ActivityResponse::createdAt).reversed())
                .limit(limit)
                .toList();
    }

    @Transactional(readOnly = true)
    public ActivityPageResponse page(String actor,
                                     String action,
                                     String targetType,
                                     LocalDate from,
                                     LocalDate to,
                                     int page,
                                     int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);

        Specification<ActivityLog> filter = (root, query, cb) -> {
            List<Predicate> where = new ArrayList<>();
            if (actor != null && !actor.isBlank()) {
                where.add(cb.like(cb.lower(root.get("actorName")),
                        "%" + actor.trim().toLowerCase() + "%"));
            }
            if (action != null && !action.isBlank()) {
                where.add(cb.equal(root.get("action"), action.trim()));
            }
            if (targetType != null && !targetType.isBlank()) {
                where.add(cb.equal(root.get("targetType"), targetType.trim()));
            }
            if (from != null) {
                where.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from.atStartOfDay()));
            }
            if (to != null) {
                where.add(cb.lessThan(root.get("createdAt"), to.plusDays(1).atStartOfDay()));
            }
            return cb.and(where.toArray(new Predicate[0]));
        };

        Page<ActivityLog> result = activityLogRepository.findAll(filter,
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt")));

        LocalDateTime auditStartedAt = activityLogRepository.findFirstByOrderByCreatedAtAsc()
                .map(ActivityLog::getCreatedAt)
                .orElse(null);

        return new ActivityPageResponse(
                result.getContent().stream().map(ActivityResponse::recorded).toList(),
                safePage,
                safeSize,
                result.getTotalElements(),
                result.getTotalPages(),
                auditStartedAt,
                safePage == 0 ? earlier() : List.of());
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> earlier() {
        LocalDateTime auditStart = activityLogRepository.findFirstByOrderByCreatedAtAsc()
                .map(ActivityLog::getCreatedAt)
                .orElse(null);

        List<ActivityResponse> events = new ArrayList<>();

        for (CourseReviewLog entry : reviewLogRepository.findAllByOrderByIdDesc()) {
            if (!beforeAudit(entry.getDecidedAt(), auditStart)) {
                continue;
            }
            User reviewer = entry.getReviewer();
            events.add(ActivityResponse.earlier(
                    entry.getDecision().name().equals("APPROVED") ? "COURSE_APPROVED" : "COURSE_REJECTED",
                    reviewer.getId(),
                    displayName(reviewer),
                    reviewer.getRole().name(),
                    "COURSE",
                    entry.getCourse().getId(),
                    entry.getCourse().getTitle(),
                    entry.getNote(),
                    entry.getDecidedAt()));
        }

        for (PaymentProof proof : paymentProofRepository.findAllByOrderByCreatedAtDesc()) {
            if (proof.getDecidedAt() == null || proof.getDecidedBy() != null
                    || !beforeAudit(proof.getDecidedAt(), auditStart)) {
                continue;
            }
            String action = proof.getStatus() == PaymentProofStatus.APPROVED
                    ? "PAYMENT_APPROVED" : "PAYMENT_REJECTED";
            events.add(ActivityResponse.earlier(
                    action,
                    null,
                    null,
                    null,
                    "PAYMENT",
                    proof.getId(),
                    "Payment #" + proof.getId(),
                    money(proof.getAmount()) + " · " + proof.getPaymentMethod()
                            + " · " + proof.getCourse().getTitle(),
                    proof.getDecidedAt()));
        }

        for (RedeemableCode code : codeRepository.findAll()) {
            if (beforeAudit(code.getCreatedAt(), auditStart)) {
                events.add(ActivityResponse.earlier(
                        "CODE_MINTED", null, null, null, "CODE", code.getId(),
                        code.getCode(), code.getCourse().getTitle(), code.getCreatedAt()));
            }
            if (code.getRedeemedAt() != null && beforeAudit(code.getRedeemedAt(), auditStart)) {
                User claimant = code.getClaimant();
                events.add(ActivityResponse.earlier(
                        "CODE_REDEEMED",
                        claimant == null ? null : claimant.getId(),
                        claimant == null ? null : displayName(claimant),
                        claimant == null ? null : claimant.getRole().name(),
                        "CODE", code.getId(), code.getCode(), code.getCourse().getTitle(),
                        code.getRedeemedAt()));
            }
            if (code.getRevokedAt() != null && beforeAudit(code.getRevokedAt(), auditStart)) {
                events.add(ActivityResponse.earlier(
                        "CODE_REVOKED", null, null, null, "CODE", code.getId(),
                        code.getCode(), code.getCourse().getTitle(), code.getRevokedAt()));
            }
        }

        for (User user : userRepository.findAll()) {
            if (beforeAudit(user.getCreatedAt(), auditStart)) {
                events.add(ActivityResponse.earlier(
                        "USER_REGISTERED", user.getId(), displayName(user),
                        user.getRole().name(), "USER", user.getId(), user.getUsername(),
                        user.getRole().name() + " · " + user.getAccountType().name(),
                        user.getCreatedAt()));
            }
        }

        return events.stream()
                .filter(item -> item.createdAt() != null)
                .sorted(Comparator.comparing(ActivityResponse::createdAt).reversed())
                .limit(EARLIER_LIMIT)
                .toList();
    }

    private boolean beforeAudit(LocalDateTime timestamp, LocalDateTime auditStart) {
        return timestamp != null && (auditStart == null || timestamp.isBefore(auditStart));
    }

    private String displayName(User user) {
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();
        return name.isEmpty() ? user.getUsername() : name;
    }

    private String money(BigDecimal amount) {
        BigDecimal value = Objects.requireNonNullElse(amount, BigDecimal.ZERO);
        return value.stripTrailingZeros().toPlainString() + " FCFA";
    }
}
