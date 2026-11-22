package com.example.sitp.course.service;

import com.example.sitp.access.model.RedeemableCode;
import com.example.sitp.access.model.RedeemableCodeStatus;
import com.example.sitp.access.repository.RedeemableCodeRepository;
import com.example.sitp.course.CourseAccessGuard;
import com.example.sitp.course.dto.ChapterCard;
import com.example.sitp.course.dto.CourseDetailResponse;
import com.example.sitp.course.dto.CourseResponse;
import com.example.sitp.course.dto.CourseReviewResponse;
import com.example.sitp.course.dto.ChapterRequest;
import com.example.sitp.course.dto.ChapterResponse;
import com.example.sitp.course.dto.CreateCourseRequest;
import com.example.sitp.course.dto.MyCourseResponse;
import com.example.sitp.course.dto.UpdateCourseRequest;
import com.example.sitp.course.exception.CourseDeletionBlockedException;
import com.example.sitp.course.exception.CourseHasPaymentHistoryException;
import com.example.sitp.course.exception.ChapterNotFoundException;
import com.example.sitp.course.exception.CourseNotFoundException;
import com.example.sitp.course.exception.CourseOwnershipException;
import com.example.sitp.course.model.Chapter;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.ChapterRepository;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.payment.repository.PaymentProofRepository;
import com.example.sitp.user.model.AccountType;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class CourseService {

    private static final Logger log = LoggerFactory.getLogger(CourseService.class);

    private final CourseRepository courseRepository;
    private final ChapterRepository chapterRepository;
    private final CourseAccessGuard guard;
    private final RedeemableCodeRepository redeemableCodeRepository;
    private final PaymentProofRepository paymentProofRepository;
    private final UserRepository userRepository;

    public CourseService(CourseRepository courseRepository,
                         ChapterRepository chapterRepository,
                         CourseAccessGuard guard,
                         RedeemableCodeRepository redeemableCodeRepository,
                         PaymentProofRepository paymentProofRepository,
                         UserRepository userRepository) {

        this.courseRepository = courseRepository;
        this.chapterRepository = chapterRepository;
        this.guard = guard;
        this.redeemableCodeRepository = redeemableCodeRepository;
        this.paymentProofRepository = paymentProofRepository;
        this.userRepository = userRepository;
    }

    public List<CourseResponse> getAll() {
        boolean priceVisible = isKnockerAMember();

        return courseRepository.findAll().stream()
                .filter(course -> course.effectiveStatus() == CourseStatus.APPROVED)
                .map(course -> CourseResponse.fromEntity(course, priceVisible))
                .toList();
    }

    public CourseDetailResponse getById(Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(CourseNotFoundException::new);

        if (course.effectiveStatus() != CourseStatus.APPROVED) {
            throw new CourseNotFoundException();
        }

        Long memberId = knockerMemberId();
        if (!guard.canAccess(memberId, course.getId())) {
            throw new com.example.sitp.common.NoAccessGrantedException();
        }

        boolean priceVisible = memberId != null;
        List<com.example.sitp.course.model.Chapter> chapters =
                chapterRepository.findByCourseIdOrderByPositionAsc(courseId);

        List<ChapterCard> cards = chapters.stream()
                .map(chapter -> ChapterCard.fromEntity(chapter, chapter.getVideoUrl()))
                .toList();

        return CourseDetailResponse.fromCards(course, cards, priceVisible);
    }

    public List<MyCourseResponse> myCourses(Long userId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return List.of();
        }

        List<RedeemableCode> codes = redeemableCodeRepository
                .findByClaimantIdAndStatus(userId, RedeemableCodeStatus.ACTIVE);

        List<MyCourseResponse> result = new ArrayList<>();
        for (RedeemableCode code : codes) {
            Course course = code.getCourse();
            boolean revoked = code.getStatus() == RedeemableCodeStatus.REVOKED;
            boolean expired = isExpired(code);
            boolean valid = !revoked && !expired;

            result.add(MyCourseResponse.builder()
                    .courseId(course.getId())
                    .courseTitle(course.getTitle())
                    .targetAudience(course.getTargetAudience().name())
                    .codeStatus(code.getStatus().name())
                    .accessUntil(computeAccessUntil(user, code))
                    .accessValid(valid)
                    .build());
        }
        return result;
    }

    public CourseResponse createCourse(CreateCourseRequest request, Long trainerId) {
        User trainer = userRepository.findById(trainerId).orElseThrow();

        Course course = Course.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .labels(request.getLabels())
                .thumbnailUrl(request.getThumbnailUrl())
                .price(request.getPrice())
                .targetAudience(request.getTargetAudience())
                .trainer(trainer)
                .status(CourseStatus.PENDING)
                .build();

        return CourseResponse.fromEntity(courseRepository.save(course), true);
    }

    public List<CourseResponse> getMyCourses(Long trainerId) {
        return courseRepository.findByTrainerId(trainerId).stream()
                .map(course -> CourseResponse.fromEntity(course, true))
                .toList();
    }

    public Course getCourseForTrainer(Long courseId, Long trainerId) {
        List<Course> owned = courseRepository.findByTrainerIdAndId(trainerId, courseId);
        if (!owned.isEmpty()) {
            return owned.get(0);
        }
        if (courseRepository.existsById(courseId)) {
            throw new CourseOwnershipException();
        }
        throw new CourseNotFoundException();
    }

    @Transactional
    public CourseResponse updateCourse(Long courseId, Long trainerId, UpdateCourseRequest request) {
        Course course = getCourseForTrainer(courseId, trainerId);

        boolean contentChanged =
                !Objects.equals(course.getTitle(), request.getTitle())
                        || !Objects.equals(course.getDescription(), request.getDescription())
                        || !Objects.equals(course.getLabels(), request.getLabels())
                        || !Objects.equals(course.getThumbnailUrl(), request.getThumbnailUrl());

        course.setTitle(request.getTitle());
        course.setDescription(request.getDescription());
        course.setLabels(request.getLabels());
        course.setThumbnailUrl(request.getThumbnailUrl());
        course.setPrice(request.getPrice());

        if (contentChanged && course.effectiveStatus() == CourseStatus.APPROVED) {
            course.setStatus(CourseStatus.PENDING);
            course.setReviewNote(null);
        }

        return CourseResponse.fromEntity(courseRepository.save(course), true);
    }

    @Transactional
    public void deleteCourse(Long courseId, Long trainerId) {
        Course course = getCourseForTrainer(courseId, trainerId);

        if (!redeemableCodeRepository.findByCourseId(courseId).isEmpty()) {
            throw new CourseDeletionBlockedException();
        }
        if (paymentProofRepository.existsByCourseId(courseId)) {
            throw new CourseHasPaymentHistoryException();
        }
        chapterRepository.deleteByCourseId(courseId);
        courseRepository.delete(course);
    }

    @Transactional
    public CourseResponse submitForReview(Long courseId, Long trainerId) {
        Course course = getCourseForTrainer(courseId, trainerId);

        if (course.effectiveStatus() == CourseStatus.APPROVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This course is already approved.");
        }
        course.setStatus(CourseStatus.PENDING);
        course.setReviewNote(null);
        return CourseResponse.fromEntity(courseRepository.save(course), true);
    }

    @Transactional(readOnly = true)
    public List<CourseReviewResponse> pendingReview() {
        return courseRepository.findByStatusOrderByIdAsc(CourseStatus.PENDING).stream()
                .map(CourseReviewResponse::fromEntity)
                .toList();
    }

    @Transactional
    public CourseReviewResponse approveCourse(Long courseId, Long reviewerId) {
        Course course = courseRepository.findById(courseId).orElseThrow(CourseNotFoundException::new);
        requirePending(course);

        course.setStatus(CourseStatus.APPROVED);
        course.setReviewNote(null);
        log.info("Course {} approved by user {}.", courseId, reviewerId);
        return CourseReviewResponse.fromEntity(courseRepository.save(course));
    }

    @Transactional
    public CourseReviewResponse rejectCourse(Long courseId, Long reviewerId, String reason) {
        Course course = courseRepository.findById(courseId).orElseThrow(CourseNotFoundException::new);
        requirePending(course);

        course.setStatus(CourseStatus.REJECTED);
        course.setReviewNote(reason);
        log.info("Course {} rejected by user {}: {}", courseId, reviewerId, reason);
        return CourseReviewResponse.fromEntity(courseRepository.save(course));
    }

    private void requirePending(Course course) {
        if (course.effectiveStatus() != CourseStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a pending course can be reviewed.");
        }
    }

    private void markForReview(Course course) {
        if (course.effectiveStatus() == CourseStatus.APPROVED) {
            course.setStatus(CourseStatus.PENDING);
            course.setReviewNote(null);
            courseRepository.save(course);
        }
    }

    public CourseDetailResponse getTrainerCourseDetail(Long courseId, Long trainerId) {
        Course course = getCourseForTrainer(courseId, trainerId);

        List<com.example.sitp.course.model.Chapter> chapters =
                chapterRepository.findByCourseIdOrderByPositionAsc(courseId);

        return CourseDetailResponse.from(course, chapters, true);
    }

    @Transactional
    public ChapterResponse createChapter(Long courseId, Long trainerId, ChapterRequest request) {
        Course course = getCourseForTrainer(courseId, trainerId);
        markForReview(course);

        Chapter last = chapterRepository.findFirstByCourseIdOrderByPositionDesc(courseId);
        int position = request.getPosition() != null
                ? request.getPosition()
                : (last != null ? last.getPosition() + 1 : 1);

        Chapter chapter = Chapter.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .labels(request.getLabels())
                .thumbnailUrl(request.getThumbnailUrl())
                .videoUrl(request.getVideoUrl())
                .position(position)
                .course(course)
                .build();

        return ChapterResponse.fromEntity(chapterRepository.save(chapter));
    }

    @Transactional
    public ChapterResponse updateChapter(Long chapterId, Long trainerId, ChapterRequest request) {
        Chapter chapter = chapterForTrainer(chapterId, trainerId);
        markForReview(chapter.getCourse());

        chapter.setTitle(request.getTitle());
        chapter.setDescription(request.getDescription());
        chapter.setLabels(request.getLabels());
        chapter.setThumbnailUrl(request.getThumbnailUrl());
        chapter.setVideoUrl(request.getVideoUrl());
        if (request.getPosition() != null) {
            chapter.setPosition(request.getPosition());
        }

        return ChapterResponse.fromEntity(chapterRepository.save(chapter));
    }

    @Transactional
    public void deleteChapter(Long chapterId, Long trainerId) {
        Chapter chapter = chapterForTrainer(chapterId, trainerId);
        markForReview(chapter.getCourse());

        chapterRepository.delete(chapter);
    }

    private Chapter chapterForTrainer(Long chapterId, Long trainerId) {
        Chapter chapter = chapterRepository.findById(chapterId)
                .orElseThrow(ChapterNotFoundException::new);

        User trainer = chapter.getCourse().getTrainer();
        if (trainer == null || !trainer.getId().equals(trainerId)) {
            if (courseRepository.existsById(chapter.getCourse().getId())) {
                throw new CourseOwnershipException();
            }
            throw new CourseNotFoundException();
        }
        return chapter;
    }

    private boolean isExpired(RedeemableCode code) {
        if (code.getValidityDays() == null || code.getRedeemedAt() == null) {
            return false;
        }
        return code.getRedeemedAt().plusDays(code.getValidityDays()).isBefore(LocalDateTime.now());
    }

    private String computeAccessUntil(User user, RedeemableCode code) {
        if (user.getAccountType() == AccountType.OUTSIDER || code.getValidityDays() == null) {
            return "lifetime";
        }
        LocalDateTime expiresAt = code.getRedeemedAt().plusDays(code.getValidityDays());
        long daysLeft = ChronoUnit.DAYS.between(LocalDateTime.now(), expiresAt);
        return Math.max(daysLeft, 0) + " days left";
    }

    private boolean isKnockerAMember() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null
                && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof Long;
    }

    private Long knockerMemberId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        return authentication.getPrincipal() instanceof Long id ? id : null;
    }
}
