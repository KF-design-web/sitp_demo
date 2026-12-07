package com.example.sitp.course.service.impl;

import com.example.sitp.course.service.CourseService;
import com.example.sitp.access.model.RedeemableCode;
import com.example.sitp.access.model.RedeemableCodeStatus;
import com.example.sitp.access.repository.RedeemableCodeRepository;
import com.example.sitp.activity.model.ActivityAction;
import com.example.sitp.activity.model.ActivityTargetType;
import com.example.sitp.activity.service.ActivityLogger;
import com.example.sitp.assessment.repository.AssessmentGrantRepository;
import com.example.sitp.certificate.repository.CertificateRepository;
import com.example.sitp.course.CourseAccessGuard;
import com.example.sitp.course.VideoLink;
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
import com.example.sitp.course.exception.CategoryNotFoundException;
import com.example.sitp.course.exception.CourseOwnershipException;
import com.example.sitp.course.exception.InvalidVideoLinkException;
import com.example.sitp.course.model.Audience;
import com.example.sitp.course.model.Category;
import com.example.sitp.course.model.Chapter;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseReviewLog;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.ChapterNoteRepository;
import com.example.sitp.course.repository.ChapterRepository;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.course.repository.CategoryRepository;
import com.example.sitp.course.repository.CourseReviewLogRepository;
import com.example.sitp.exam.repository.ExamRepository;
import com.example.sitp.notification.repository.NotificationRepository;
import com.example.sitp.payment.repository.PaymentProofRepository;
import com.example.sitp.progress.model.ChapterProgress;
import com.example.sitp.progress.model.ProgressStatus;
import com.example.sitp.progress.repository.ChapterProgressRepository;
import com.example.sitp.progress.repository.EnrollmentRepository;
import com.example.sitp.rating.repository.CourseRatingRepository;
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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class CourseServiceImpl implements CourseService {

    private static final Logger log = LoggerFactory.getLogger(CourseServiceImpl.class);

    private final CourseRepository courseRepository;
    private final ChapterRepository chapterRepository;
    private final ChapterNoteRepository noteRepository;
    private final CourseAccessGuard guard;
    private final RedeemableCodeRepository redeemableCodeRepository;
    private final PaymentProofRepository paymentProofRepository;
    private final UserRepository userRepository;
    private final CourseReviewLogRepository reviewLogRepository;
    private final CategoryRepository categoryRepository;
    private final AssessmentGrantRepository assessmentGrantRepository;
    private final NotificationRepository notificationRepository;
    private final ChapterProgressRepository progressRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final CertificateRepository certificateRepository;
    private final CourseRatingRepository ratingRepository;
    private final ExamRepository examRepository;
    private final ActivityLogger activityLogger;

    public CourseServiceImpl(CourseRepository courseRepository,
                         ChapterRepository chapterRepository,
                         ChapterNoteRepository noteRepository,
                         CourseAccessGuard guard,
                         RedeemableCodeRepository redeemableCodeRepository,
                         PaymentProofRepository paymentProofRepository,
                         UserRepository userRepository,
                         CourseReviewLogRepository reviewLogRepository,
                         CategoryRepository categoryRepository,
                         ChapterProgressRepository progressRepository,
                         EnrollmentRepository enrollmentRepository,
                         CertificateRepository certificateRepository,
                         CourseRatingRepository ratingRepository,
                         ExamRepository examRepository,
                         AssessmentGrantRepository assessmentGrantRepository,
                         NotificationRepository notificationRepository,
                         ActivityLogger activityLogger) {

        this.courseRepository = courseRepository;
        this.chapterRepository = chapterRepository;
        this.noteRepository = noteRepository;
        this.guard = guard;
        this.redeemableCodeRepository = redeemableCodeRepository;
        this.paymentProofRepository = paymentProofRepository;
        this.userRepository = userRepository;
        this.reviewLogRepository = reviewLogRepository;
        this.categoryRepository = categoryRepository;
        this.progressRepository = progressRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.certificateRepository = certificateRepository;
        this.ratingRepository = ratingRepository;
        this.examRepository = examRepository;
        this.assessmentGrantRepository = assessmentGrantRepository;
        this.notificationRepository = notificationRepository;
        this.activityLogger = activityLogger;
    }

    @Transactional(readOnly = true)
    public List<CourseResponse> getAll() {
        boolean priceVisible = isKnockerAMember();

        return courseRepository.findAll().stream()
                .filter(course -> course.effectiveStatus() == CourseStatus.APPROVED)
                .map(course -> CourseResponse.fromEntity(course, priceVisible))
                .toList();
    }

    @Transactional(readOnly = true)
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

        Map<Long, Course> courses = new LinkedHashMap<>();
        Map<Long, RedeemableCode> grants = new LinkedHashMap<>();
        RedeemableCode bestInternCode = null;

        for (RedeemableCode code : codes) {
            Course course = code.getCourse();
            if (course.effectiveStatus() != CourseStatus.APPROVED) {
                continue;
            }
            putBestGrant(courses, grants, course, code);
            if (user.getAccountType() == AccountType.INTERN
                    && course.getTargetAudience() == Audience.INTERN
                    && !isExpired(code)
                    && (bestInternCode == null || isBetterGrant(code, bestInternCode))) {
                bestInternCode = code;
            }
        }

        if (bestInternCode != null) {
            for (Course course : courseRepository.findAll()) {
                if (course.effectiveStatus() == CourseStatus.APPROVED
                        && course.getTargetAudience() == Audience.INTERN) {
                    courses.put(course.getId(), course);
                    grants.put(course.getId(), bestInternCode);
                }
            }
        }

        List<MyCourseResponse> result = new ArrayList<>();
        for (Map.Entry<Long, Course> entry : courses.entrySet()) {
            Course course = entry.getValue();
            RedeemableCode code = grants.get(entry.getKey());
            List<Chapter> chapters = chapterRepository.findByCourseIdOrderByPositionAsc(course.getId());
            Map<Long, ProgressStatus> progress = progressByChapter(userId, course.getId());
            int completed = (int) chapters.stream()
                    .filter(chapter -> progress.get(chapter.getId()) == ProgressStatus.COMPLETED)
                    .count();
            Long resumeChapterId = resumeChapterId(chapters, progress);

            result.add(MyCourseResponse.builder()
                    .courseId(course.getId())
                    .courseTitle(course.getTitle())
                    .firstChapterId(resumeChapterId)
                    .progressPercent(chapters.isEmpty()
                            ? 0
                            : (int) Math.round(100.0 * completed / chapters.size()))
                    .targetAudience(course.getTargetAudience().name())
                    .codeStatus(code.getStatus().name())
                    .accessUntil(computeAccessUntil(user, code))
                    .accessValid(!isExpired(code))
                    .build());
        }
        return result;
    }

    private Map<Long, ProgressStatus> progressByChapter(Long userId, Long courseId) {
        Map<Long, ProgressStatus> byChapter = new HashMap<>();
        for (ChapterProgress progress : progressRepository.findByUserIdAndChapterCourseId(userId, courseId)) {
            byChapter.put(progress.getChapter().getId(), progress.getStatus());
        }
        return byChapter;
    }

    private Long resumeChapterId(List<Chapter> chapters, Map<Long, ProgressStatus> progress) {
        Long unfinishedWithoutVideo = null;
        for (Chapter chapter : chapters) {
            if (progress.get(chapter.getId()) == ProgressStatus.COMPLETED) {
                continue;
            }
            if (hasVideo(chapter)) {
                return chapter.getId();
            }
            if (unfinishedWithoutVideo == null) {
                unfinishedWithoutVideo = chapter.getId();
            }
        }
        if (unfinishedWithoutVideo != null) {
            return unfinishedWithoutVideo;
        }
        return chapters.stream()
                .filter(CourseServiceImpl::hasVideo)
                .map(Chapter::getId)
                .findFirst()
                .orElseGet(() -> chapters.isEmpty() ? null : chapters.get(0).getId());
    }

    private static boolean hasVideo(Chapter chapter) {
        return chapter.getVideoUrl() != null && !chapter.getVideoUrl().isBlank();
    }

    private void putBestGrant(Map<Long, Course> courses,
                              Map<Long, RedeemableCode> grants,
                              Course course,
                              RedeemableCode candidate) {
        RedeemableCode current = grants.get(course.getId());
        if (current == null || isBetterGrant(candidate, current)) {
            courses.put(course.getId(), course);
            grants.put(course.getId(), candidate);
        }
    }

    private boolean isBetterGrant(RedeemableCode candidate, RedeemableCode current) {
        boolean candidateExpired = isExpired(candidate);
        boolean currentExpired = isExpired(current);
        if (candidateExpired != currentExpired) {
            return !candidateExpired;
        }
        if (candidate.getValidityDays() == null) {
            return current.getValidityDays() != null;
        }
        if (current.getValidityDays() == null) {
            return false;
        }
        if (candidate.getRedeemedAt() == null || current.getRedeemedAt() == null) {
            return false;
        }
        return candidate.getRedeemedAt().plusDays(candidate.getValidityDays())
                .isAfter(current.getRedeemedAt().plusDays(current.getValidityDays()));
    }

    @Transactional
    public CourseResponse createCourse(CreateCourseRequest request, Long trainerId) {
        User trainer = userRepository.findById(trainerId).orElseThrow();

        Course course = Course.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .labels(request.getLabels())
                .thumbnailUrl(request.getThumbnailUrl())
                .price(request.getPrice())
                .targetAudience(request.getTargetAudience())
                .category(resolveCategory(request.getCategoryId()))
                .trainer(trainer)
                .status(CourseStatus.PENDING)
                .build();

        Course saved = courseRepository.save(course);
        activityLogger.recordAs(trainerId, ActivityAction.COURSE_CREATED,
                ActivityTargetType.COURSE, saved.getId(), saved.getTitle(),
                saved.getTargetAudience().name() + " · PENDING");
        return CourseResponse.fromEntity(saved, true);
    }

    @Transactional(readOnly = true)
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
        if (request.getCategoryId() != null) {
            course.setCategory(resolveCategory(request.getCategoryId()));
        }

        if (contentChanged && course.effectiveStatus() == CourseStatus.APPROVED) {
            course.setStatus(CourseStatus.PENDING);
            course.setReviewNote(null);
        }

        Course saved = courseRepository.save(course);
        activityLogger.recordAs(trainerId, ActivityAction.COURSE_UPDATED,
                ActivityTargetType.COURSE, saved.getId(), saved.getTitle(),
                contentChanged ? "Content changed · " + saved.effectiveStatus().name()
                        : "Price or category updated · " + saved.effectiveStatus().name());
        return CourseResponse.fromEntity(saved, true);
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
        noteRepository.deleteByCourseId(courseId);
        progressRepository.deleteByChapterCourseId(courseId);
        enrollmentRepository.deleteByCourseId(courseId);
        certificateRepository.deleteByCourseId(courseId);
        ratingRepository.deleteByCourseId(courseId);
        examRepository.deleteByCourseId(courseId);
        assessmentGrantRepository.deleteByCourseId(courseId);
        notificationRepository.deleteByCourseId(courseId);
        chapterRepository.deleteByCourseId(courseId);
        reviewLogRepository.deleteByCourseId(courseId);
        courseRepository.delete(course);
        activityLogger.recordAs(trainerId, ActivityAction.COURSE_DELETED,
                ActivityTargetType.COURSE, courseId, course.getTitle(), null);
    }

    @Transactional
    public CourseResponse submitForReview(Long courseId, Long trainerId) {
        Course course = getCourseForTrainer(courseId, trainerId);

        if (course.effectiveStatus() == CourseStatus.APPROVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This course is already approved.");
        }
        course.setStatus(CourseStatus.PENDING);
        course.setReviewNote(null);
        course.setReviewedAt(null);
        Course saved = courseRepository.save(course);
        activityLogger.recordAs(trainerId, ActivityAction.COURSE_SUBMITTED,
                ActivityTargetType.COURSE, saved.getId(), saved.getTitle(), "Sent back to review");
        return CourseResponse.fromEntity(saved, true);
    }

    @Transactional(readOnly = true)
    public List<CourseReviewResponse> pendingReview() {
        return courseRepository.findByStatusOrderByIdAsc(CourseStatus.PENDING).stream()
                .map(CourseReviewResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CourseReviewResponse> reviewHistory() {
        Map<Long, String> decidedBy = latestReviewerNames();
        return courseRepository.findAllByOrderByIdDesc().stream()
                .map(course -> CourseReviewResponse.fromEntity(course, decidedBy.get(course.getId())))
                .toList();
    }

    private Map<Long, String> latestReviewerNames() {
        Map<Long, String> names = new HashMap<>();
        for (CourseReviewLog entry : reviewLogRepository.findAllByOrderByIdDesc()) {
            User reviewer = entry.getReviewer();
            names.putIfAbsent(entry.getCourse().getId(),
                    (reviewer.getFirstName() + " " + reviewer.getLastName()).trim());
        }
        return names;
    }

    @Transactional
    public int backfillLegacyReviewedAt() {
        int stamped = courseRepository.stampReviewedAt(
                LEGACY_REVIEW_STAMP, List.of(CourseStatus.APPROVED, CourseStatus.REJECTED));
        if (stamped > 0) {
            log.info("Backfilled reviewed_at for {} legacy decided course(s).", stamped);
        }
        return stamped;
    }

    @Transactional
    public CourseReviewResponse approveCourse(Long courseId, Long reviewerId) {
        Course course = courseRepository.findById(courseId).orElseThrow(CourseNotFoundException::new);
        requirePending(course);

        LocalDateTime decidedAt = LocalDateTime.now();
        course.setStatus(CourseStatus.APPROVED);
        course.setReviewNote(null);
        course.setReviewedAt(decidedAt);
        Course saved = courseRepository.save(course);
        recordDecision(saved, reviewerId, CourseStatus.APPROVED, null, decidedAt);
        activityLogger.recordAs(reviewerId, ActivityAction.COURSE_APPROVED,
                ActivityTargetType.COURSE, saved.getId(), saved.getTitle(), null);
        log.info("Course {} approved by user {}.", courseId, reviewerId);
        return CourseReviewResponse.fromEntity(saved);
    }

    @Transactional
    public CourseReviewResponse rejectCourse(Long courseId, Long reviewerId, String reason) {
        Course course = courseRepository.findById(courseId).orElseThrow(CourseNotFoundException::new);
        requirePending(course);

        LocalDateTime decidedAt = LocalDateTime.now();
        course.setStatus(CourseStatus.REJECTED);
        course.setReviewNote(reason);
        course.setReviewedAt(decidedAt);
        Course saved = courseRepository.save(course);
        recordDecision(saved, reviewerId, CourseStatus.REJECTED, reason, decidedAt);
        activityLogger.recordAs(reviewerId, ActivityAction.COURSE_REJECTED,
                ActivityTargetType.COURSE, saved.getId(), saved.getTitle(), reason);
        log.info("Course {} rejected by user {}: {}", courseId, reviewerId, reason);
        return CourseReviewResponse.fromEntity(saved);
    }

    private void recordDecision(Course course, Long reviewerId, CourseStatus decision,
                                String note, LocalDateTime decidedAt) {
        reviewLogRepository.save(CourseReviewLog.builder()
                .course(course)
                .reviewer(userRepository.getReferenceById(reviewerId))
                .decision(decision)
                .note(note)
                .decidedAt(decidedAt)
                .build());
    }

    private void requirePending(Course course) {
        if (course.effectiveStatus() != CourseStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a pending course can be reviewed.");
        }
    }

    public void markForReview(Course course) {
        if (course.effectiveStatus() == CourseStatus.APPROVED) {
            course.setStatus(CourseStatus.PENDING);
            course.setReviewNote(null);
            course.setReviewedAt(null);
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
        requireSupportedVideoLink(request.getVideoUrl());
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

        Chapter saved = chapterRepository.save(chapter);
        activityLogger.recordAs(trainerId, ActivityAction.CHAPTER_CREATED,
                ActivityTargetType.CHAPTER, saved.getId(), saved.getTitle(),
                course.getTitle());
        return ChapterResponse.fromEntity(saved);
    }

    @Transactional
    public ChapterResponse updateChapter(Long chapterId, Long trainerId, ChapterRequest request) {
        Chapter chapter = chapterForTrainer(chapterId, trainerId);
        requireSupportedVideoLink(request.getVideoUrl());
        markForReview(chapter.getCourse());

        chapter.setTitle(request.getTitle());
        chapter.setDescription(request.getDescription());
        chapter.setLabels(request.getLabels());
        chapter.setThumbnailUrl(request.getThumbnailUrl());
        chapter.setVideoUrl(request.getVideoUrl());
        if (request.getPosition() != null) {
            chapter.setPosition(request.getPosition());
        }

        Chapter saved = chapterRepository.save(chapter);
        activityLogger.recordAs(trainerId, ActivityAction.CHAPTER_UPDATED,
                ActivityTargetType.CHAPTER, saved.getId(), saved.getTitle(),
                saved.getCourse().getTitle());
        return ChapterResponse.fromEntity(saved);
    }

    @Transactional
    public void deleteChapter(Long chapterId, Long trainerId) {
        Chapter chapter = chapterForTrainer(chapterId, trainerId);
        markForReview(chapter.getCourse());

        String title = chapter.getTitle();
        String courseTitle = chapter.getCourse().getTitle();
        noteRepository.deleteByChapterId(chapterId);
        progressRepository.deleteByChapterId(chapterId);
        chapterRepository.delete(chapter);
        activityLogger.recordAs(trainerId, ActivityAction.CHAPTER_DELETED,
                ActivityTargetType.CHAPTER, chapterId, title, courseTitle);
    }

    private void requireSupportedVideoLink(String videoUrl) {
        if (!VideoLink.isSupported(videoUrl)) {
            throw new InvalidVideoLinkException();
        }
    }

    public Chapter chapterForTrainer(Long chapterId, Long trainerId) {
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

    private Category resolveCategory(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        return categoryRepository.findById(categoryId)
                .orElseThrow(CategoryNotFoundException::new);
    }

    private Long knockerMemberId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        return authentication.getPrincipal() instanceof Long id ? id : null;
    }
}
