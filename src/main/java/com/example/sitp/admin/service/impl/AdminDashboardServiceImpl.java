package com.example.sitp.admin.service.impl;

import com.example.sitp.admin.service.AdminDashboardService;
import com.example.sitp.access.model.RedeemableCodeStatus;
import com.example.sitp.access.repository.RedeemableCodeRepository;
import com.example.sitp.activity.service.ActivityLogService;
import com.example.sitp.admin.dto.AdminOperationsResponse;
import com.example.sitp.admin.dto.AdminOverviewResponse;
import com.example.sitp.admin.dto.AdminRevenueResponse;
import com.example.sitp.admin.dto.AdminUserPageResponse;
import com.example.sitp.admin.dto.AdminUserResponse;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.CategoryRepository;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.payment.model.PaymentProof;
import com.example.sitp.payment.model.PaymentProofStatus;
import com.example.sitp.payment.repository.PaymentProofRepository;
import com.example.sitp.user.model.AccountType;
import com.example.sitp.user.model.Role;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AdminDashboardServiceImpl implements AdminDashboardService {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final CategoryRepository categoryRepository;
    private final PaymentProofRepository paymentProofRepository;
    private final RedeemableCodeRepository codeRepository;
    private final ActivityLogService activityLogService;

    public AdminDashboardServiceImpl(UserRepository userRepository,
                                 CourseRepository courseRepository,
                                 CategoryRepository categoryRepository,
                                 PaymentProofRepository paymentProofRepository,
                                 RedeemableCodeRepository codeRepository,
                                 ActivityLogService activityLogService) {
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.categoryRepository = categoryRepository;
        this.paymentProofRepository = paymentProofRepository;
        this.codeRepository = codeRepository;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public AdminOverviewResponse overview() {
        return new AdminOverviewResponse(
                LocalDateTime.now(),
                money(),
                people(),
                catalog(),
                access(),
                attention(),
                trainers(),
                activityLogService.recent(8));
    }

    @Transactional(readOnly = true)
    public AdminRevenueResponse revenue(String period, Long courseId, Long trainerId, Long learnerId) {
        RevenueWindow window = revenueWindow(period);
        List<PaymentProof> all = paymentProofRepository.findAllByOrderByCreatedAtDesc();

        Map<Long, String> courseNames = new LinkedHashMap<>();
        Map<Long, String> trainerNames = new LinkedHashMap<>();
        Map<Long, String> learnerNames = new LinkedHashMap<>();
        for (PaymentProof proof : all) {
            Course course = proof.getCourse();
            if (course != null) {
                courseNames.putIfAbsent(course.getId(), course.getTitle());
                if (course.getTrainer() != null) {
                    trainerNames.putIfAbsent(course.getTrainer().getId(), displayName(course.getTrainer()));
                }
            }
            if (proof.getUploader() != null) {
                learnerNames.putIfAbsent(proof.getUploader().getId(), displayName(proof.getUploader()));
            }
        }

        List<PaymentProof> scoped = all.stream()
                .filter(proof -> courseId == null
                        || (proof.getCourse() != null && courseId.equals(proof.getCourse().getId())))
                .filter(proof -> trainerId == null
                        || (proof.getCourse() != null
                        && proof.getCourse().getTrainer() != null
                        && trainerId.equals(proof.getCourse().getTrainer().getId())))
                .filter(proof -> learnerId == null
                        || (proof.getUploader() != null && learnerId.equals(proof.getUploader().getId())))
                .toList();

        Map<LocalDate, BigDecimal[]> buckets = new LinkedHashMap<>();
        for (LocalDate date : bucketDates(window)) {
            buckets.put(date, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        }

        long collectedCount = 0;
        long requestedCount = 0;
        for (PaymentProof proof : scoped) {
            if (proof.getCreatedAt() != null) {
                LocalDate day = proof.getCreatedAt().toLocalDate();
                if (inWindow(day, window)) {
                    BigDecimal[] bucket = buckets.get(bucketKey(day, window.granularity()));
                    if (bucket != null) {
                        bucket[1] = bucket[1].add(zero(proof.getAmount()));
                        requestedCount++;
                    }
                }
            }
            if (proof.getStatus() == PaymentProofStatus.APPROVED && proof.getDecidedAt() != null) {
                LocalDate day = proof.getDecidedAt().toLocalDate();
                if (inWindow(day, window)) {
                    BigDecimal[] bucket = buckets.get(bucketKey(day, window.granularity()));
                    if (bucket != null) {
                        bucket[0] = bucket[0].add(zero(proof.getAmount()));
                        collectedCount++;
                    }
                }
            }
        }

        BigDecimal collected = BigDecimal.ZERO;
        BigDecimal requested = BigDecimal.ZERO;
        List<AdminRevenueResponse.Point> points = new ArrayList<>();
        for (Map.Entry<LocalDate, BigDecimal[]> entry : buckets.entrySet()) {
            collected = collected.add(entry.getValue()[0]);
            requested = requested.add(entry.getValue()[1]);
            points.add(new AdminRevenueResponse.Point(
                    entry.getKey(), entry.getValue()[0], entry.getValue()[1]));
        }

        return new AdminRevenueResponse(
                LocalDateTime.now(),
                window.period(),
                window.granularity().name(),
                window.from(),
                window.to(),
                collected,
                requested,
                collectedCount,
                requestedCount,
                points,
                options(courseNames),
                options(trainerNames),
                options(learnerNames));
    }

    @Transactional(readOnly = true)
    public AdminOperationsResponse operations() {
        long pendingReviews = courseRepository.countByStatus(CourseStatus.PENDING);
        long pendingPayments = paymentProofRepository.countByStatus(PaymentProofStatus.PENDING);

        return new AdminOperationsResponse(
                LocalDateTime.now(),
                pendingReviews,
                pendingPayments,
                codeRepository.countByStatus(RedeemableCodeStatus.ACTIVE),
                courseRepository.count(),
                attention(),
                activityLogService.recent(5));
    }

    @Transactional(readOnly = true)
    public AdminUserPageResponse users(String search,
                                       String role,
                                       String accountType,
                                       Boolean enabled,
                                       int page,
                                       int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String needle = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);

        List<User> filtered = userRepository.findAll().stream()
                .filter(user -> needle.isEmpty() || matches(user, needle))
                .filter(user -> role == null || role.isBlank()
                        || user.getRole().name().equalsIgnoreCase(role))
                .filter(user -> accountType == null || accountType.isBlank()
                        || user.getAccountType().name().equalsIgnoreCase(accountType))
                .filter(user -> enabled == null || user.isEnabled() == enabled)
                .sorted(Comparator.comparing(User::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        int from = Math.min(safePage * safeSize, filtered.size());
        int to = Math.min(from + safeSize, filtered.size());
        List<AdminUserResponse> items = filtered.subList(from, to).stream()
                .map(AdminUserResponse::fromEntity)
                .toList();

        int totalPages = (int) Math.ceil((double) filtered.size() / safeSize);
        return new AdminUserPageResponse(items, filtered.size(), safePage, safeSize, totalPages);
    }

    private AdminOverviewResponse.Money money() {
        BigDecimal collected = zero(paymentProofRepository.sumAmountByStatus(PaymentProofStatus.APPROVED));
        BigDecimal awaiting = zero(paymentProofRepository.sumAmountByStatus(PaymentProofStatus.PENDING));
        long pendingCount = paymentProofRepository.countByStatus(PaymentProofStatus.PENDING);
        BigDecimal collectedLast30 = zero(paymentProofRepository.sumAmountByStatusSince(
                PaymentProofStatus.APPROVED, LocalDateTime.now().minusDays(30)));

        List<AdminOverviewResponse.MethodTotal> byMethod =
                paymentProofRepository.totalsByMethod(PaymentProofStatus.APPROVED).stream()
                        .map(row -> new AdminOverviewResponse.MethodTotal(
                                String.valueOf(row[0]),
                                ((Number) row[1]).longValue(),
                                zero((BigDecimal) row[2])))
                        .toList();

        return new AdminOverviewResponse.Money(
                collected, awaiting, pendingCount, collectedLast30, byMethod, last30Days());
    }

    private List<AdminOverviewResponse.DayPoint> last30Days() {
        LocalDate start = LocalDate.now().minusDays(29);
        Map<LocalDate, BigDecimal[]> buckets = new LinkedHashMap<>();
        for (int i = 0; i < 30; i++) {
            buckets.put(start.plusDays(i), new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        }

        LocalDateTime startAt = start.atStartOfDay();
        for (PaymentProof proof : paymentProofRepository.findAllByOrderByCreatedAtDesc()) {
            if (proof.getCreatedAt() != null && !proof.getCreatedAt().isBefore(startAt)) {
                LocalDate day = proof.getCreatedAt().toLocalDate();
                BigDecimal[] bucket = buckets.get(day);
                if (bucket != null) {
                    bucket[1] = bucket[1].add(zero(proof.getAmount()));
                }
            }
            if (proof.getStatus() == PaymentProofStatus.APPROVED
                    && proof.getDecidedAt() != null
                    && !proof.getDecidedAt().isBefore(startAt)) {
                LocalDate day = proof.getDecidedAt().toLocalDate();
                BigDecimal[] bucket = buckets.get(day);
                if (bucket != null) {
                    bucket[0] = bucket[0].add(zero(proof.getAmount()));
                }
            }
        }

        return buckets.entrySet().stream()
                .map(entry -> new AdminOverviewResponse.DayPoint(
                        entry.getKey(), entry.getValue()[0], entry.getValue()[1]))
                .toList();
    }

    private AdminOverviewResponse.People people() {
        Map<String, Long> byRole = new LinkedHashMap<>();
        for (Role role : Role.values()) {
            byRole.put(role.name(), userRepository.countByRole(role));
        }

        Map<String, Long> byAccountType = new LinkedHashMap<>();
        for (AccountType type : AccountType.values()) {
            byAccountType.put(type.name(), userRepository.countByAccountType(type));
        }

        long total = userRepository.count();
        long enabled = userRepository.countByEnabled(true);

        return new AdminOverviewResponse.People(
                total,
                enabled,
                total - enabled,
                userRepository.countByCreatedAtAfter(LocalDateTime.now().minusDays(7)),
                userRepository.countByCreatedAtAfter(LocalDateTime.now().minusDays(30)),
                byRole,
                byAccountType);
    }

    private AdminOverviewResponse.Catalog catalog() {
        List<Course> courses = courseRepository.findAll();

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (CourseStatus status : CourseStatus.values()) {
            byStatus.put(status.name(), 0L);
        }
        for (Course course : courses) {
            byStatus.merge(course.effectiveStatus().name(), 1L, Long::sum);
        }

        long uncategorised = courses.stream()
                .filter(course -> course.getCategory() == null)
                .count();

        Set<Long> trainerIds = courses.stream()
                .map(Course::getTrainer)
                .filter(Objects::nonNull)
                .map(User::getId)
                .collect(Collectors.toSet());

        List<AdminOverviewResponse.CategoryCount> categories =
                categoryRepository.findAllByOrderByNameAsc().stream()
                        .map(category -> new AdminOverviewResponse.CategoryCount(
                                category.getId(),
                                category.getName(),
                                courseRepository.countByCategoryId(category.getId())))
                        .toList();

        return new AdminOverviewResponse.Catalog(
                courses.size(), byStatus, uncategorised, trainerIds.size(), categories);
    }

    private AdminOverviewResponse.Access access() {
        long total = codeRepository.count();
        long claimed = codeRepository.countByClaimantIsNotNull();

        return new AdminOverviewResponse.Access(
                total,
                codeRepository.countByStatus(RedeemableCodeStatus.ACTIVE),
                claimed,
                codeRepository.countByStatus(RedeemableCodeStatus.REVOKED),
                codeRepository.countByRedeemedAtAfter(LocalDateTime.now().minusDays(30)));
    }

    private AdminOverviewResponse.Attention attention() {
        List<Course> pendingCourses = courseRepository.findByStatusOrderByIdAsc(CourseStatus.PENDING);
        List<PaymentProof> pendingProofs = paymentProofRepository.findByStatus(PaymentProofStatus.PENDING);

        List<AdminOverviewResponse.PendingReview> reviews = pendingCourses.stream()
                .map(course -> new AdminOverviewResponse.PendingReview(
                        course.getId(),
                        course.getTitle(),
                        course.getTrainer() == null ? "Unassigned" : displayName(course.getTrainer()),
                        course.getCreatedAt(),
                        ageDays(course.getCreatedAt())))
                .toList();

        List<AdminOverviewResponse.PendingPayment> payments = pendingProofs.stream()
                .map(proof -> new AdminOverviewResponse.PendingPayment(
                        proof.getId(),
                        zero(proof.getAmount()),
                        proof.getPaymentMethod(),
                        displayName(proof.getUploader()),
                        proof.getCourse().getTitle(),
                        proof.getCreatedAt(),
                        ageDays(proof.getCreatedAt())))
                .toList();

        Integer oldestReviewDays = reviews.stream()
                .map(AdminOverviewResponse.PendingReview::ageDays)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(null);

        Integer oldestPaymentDays = payments.stream()
                .map(AdminOverviewResponse.PendingPayment::ageDays)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(null);

        return new AdminOverviewResponse.Attention(
                reviews, payments, oldestReviewDays, oldestPaymentDays);
    }

    private List<AdminOverviewResponse.TrainerActivity> trainers() {
        List<AdminOverviewResponse.TrainerActivity> rows = new ArrayList<>();
        for (User trainer : userRepository.findByRole(Role.TRAINER)) {
            long courses = courseRepository.countByTrainerId(trainer.getId());
            if (courses == 0) {
                continue;
            }
            rows.add(new AdminOverviewResponse.TrainerActivity(
                    trainer.getId(),
                    displayName(trainer),
                    courses,
                    courseRepository.countByTrainerIdAndStatus(trainer.getId(), CourseStatus.APPROVED),
                    codeRepository.countDistinctLearnersForTrainer(trainer.getId()),
                    zero(paymentProofRepository.sumAmountForTrainer(
                            trainer.getId(), PaymentProofStatus.APPROVED))));
        }

        return rows.stream()
                .sorted(Comparator.comparing(AdminOverviewResponse.TrainerActivity::revenue).reversed()
                        .thenComparing(AdminOverviewResponse.TrainerActivity::name))
                .limit(5)
                .toList();
    }

    private boolean matches(User user, String needle) {
        return contains(user.getUsername(), needle)
                || contains(user.getEmail(), needle)
                || contains(user.getFirstName(), needle)
                || contains(user.getLastName(), needle);
    }

    private boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    private Integer ageDays(LocalDateTime timestamp) {
        if (timestamp == null) {
            return null;
        }
        long days = ChronoUnit.DAYS.between(timestamp, LocalDateTime.now());
        return (int) Math.max(days, 0);
    }

    private String displayName(User user) {
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();
        return name.isEmpty() ? user.getUsername() : name;
    }

    private RevenueWindow revenueWindow(String period) {
        String key = period == null || period.isBlank()
                ? "30d"
                : period.trim().toLowerCase(Locale.ROOT);
        LocalDate today = LocalDate.now();
        return switch (key) {
            case "7d" -> new RevenueWindow("7d", today.minusDays(6), today, Granularity.DAY);
            case "90d" -> new RevenueWindow("90d", today.minusDays(89), today, Granularity.DAY);
            case "12m" -> new RevenueWindow("12m", today.withDayOfMonth(1).minusMonths(11),
                    today, Granularity.MONTH);
            default -> new RevenueWindow("30d", today.minusDays(29), today, Granularity.DAY);
        };
    }

    private List<LocalDate> bucketDates(RevenueWindow window) {
        List<LocalDate> dates = new ArrayList<>();
        if (window.granularity() == Granularity.MONTH) {
            YearMonth cursor = YearMonth.from(window.from());
            YearMonth end = YearMonth.from(window.to());
            while (!cursor.isAfter(end)) {
                dates.add(cursor.atDay(1));
                cursor = cursor.plusMonths(1);
            }
        } else {
            LocalDate cursor = window.from();
            while (!cursor.isAfter(window.to())) {
                dates.add(cursor);
                cursor = cursor.plusDays(1);
            }
        }
        return dates;
    }

    private LocalDate bucketKey(LocalDate date, Granularity granularity) {
        return granularity == Granularity.MONTH ? date.withDayOfMonth(1) : date;
    }

    private boolean inWindow(LocalDate date, RevenueWindow window) {
        return !date.isBefore(window.from()) && !date.isAfter(window.to());
    }

    private List<AdminRevenueResponse.Option> options(Map<Long, String> names) {
        return names.entrySet().stream()
                .map(entry -> new AdminRevenueResponse.Option(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(AdminRevenueResponse.Option::name,
                        String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private enum Granularity {
        DAY,
        MONTH
    }

    private record RevenueWindow(String period, LocalDate from, LocalDate to,
                                 Granularity granularity) {
    }

    private BigDecimal zero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
