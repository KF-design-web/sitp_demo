package com.example.sitp.admin.service.impl;

import com.example.sitp.admin.service.AdminPerformanceService;
import com.example.sitp.admin.dto.AdminPerformanceResponse;
import com.example.sitp.assessment.dto.CourseResultResponse;
import com.example.sitp.assessment.service.AssessmentResultService;
import com.example.sitp.assessment.service.AssessmentSettingsService;
import com.example.sitp.certificate.repository.CertificateRepository;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.ChapterRepository;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.progress.model.ChapterProgress;
import com.example.sitp.progress.model.Enrollment;
import com.example.sitp.progress.model.ProgressStatus;
import com.example.sitp.progress.repository.ChapterProgressRepository;
import com.example.sitp.progress.repository.EnrollmentRepository;
import com.example.sitp.rating.repository.CourseRatingRepository;
import com.example.sitp.user.model.Role;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class AdminPerformanceServiceImpl implements AdminPerformanceService {

    private final UserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ChapterRepository chapterRepository;
    private final ChapterProgressRepository progressRepository;
    private final CertificateRepository certificateRepository;
    private final CourseRepository courseRepository;
    private final CourseRatingRepository ratingRepository;
    private final AssessmentResultService resultService;
    private final AssessmentSettingsService settingsService;

    public AdminPerformanceServiceImpl(UserRepository userRepository,
                                   EnrollmentRepository enrollmentRepository,
                                   ChapterRepository chapterRepository,
                                   ChapterProgressRepository progressRepository,
                                   CertificateRepository certificateRepository,
                                   CourseRepository courseRepository,
                                   CourseRatingRepository ratingRepository,
                                   AssessmentResultService resultService,
                                   AssessmentSettingsService settingsService) {
        this.userRepository = userRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.chapterRepository = chapterRepository;
        this.progressRepository = progressRepository;
        this.certificateRepository = certificateRepository;
        this.courseRepository = courseRepository;
        this.ratingRepository = ratingRepository;
        this.resultService = resultService;
        this.settingsService = settingsService;
    }

    @Transactional(readOnly = true)
    public AdminPerformanceResponse performance() {
        return AdminPerformanceResponse.builder()
                .generatedAt(LocalDateTime.now())
                .assessment(settingsService.settings())
                .students(students())
                .trainers(trainers())
                .build();
    }

    private List<AdminPerformanceResponse.StudentPerformance> students() {
        List<AdminPerformanceResponse.StudentPerformance> rows = new ArrayList<>();
        for (User learner : userRepository.findByRole(Role.TRAINEE)) {
            List<Enrollment> enrollments = enrollmentRepository.findByUserId(learner.getId());
            List<CourseResultResponse> results = resultService.learnerResults(learner.getId())
                    .getResults();

            int completed = results.stream()
                    .mapToInt(CourseResultResponse::getChaptersCompleted)
                    .sum();
            int total = results.stream()
                    .mapToInt(CourseResultResponse::getChaptersTotal)
                    .sum();

            LocalDateTime lastActivity = null;
            for (ChapterProgress progress : progressRepository.findByUserId(learner.getId())) {
                LocalDateTime stamp = progress.getLastWatchedAt();
                if (stamp != null && (lastActivity == null || stamp.isAfter(lastActivity))) {
                    lastActivity = stamp;
                }
            }

            int percent = total == 0 ? 0 : (int) Math.round(100.0 * completed / total);
            long certificateCount = certificateRepository.countByHolderId(learner.getId());
            boolean chaptersComplete = !results.isEmpty()
                    && results.stream().allMatch(CourseResultResponse::isChaptersComplete);
            boolean testsPassed = results.stream().anyMatch(CourseResultResponse::isPassed);
            boolean eligibility = results.stream().anyMatch(CourseResultResponse::isEligible);
            Double grade = results.size() == 1
                    ? results.get(0).getFinalGradePercent()
                    : null;
            String eligibilityReason = eligibilityReason(results, eligibility);
            String certificateStatus;
            if (certificateCount > 0) {
                certificateStatus = "ISSUED";
            } else if (eligibility) {
                certificateStatus = "ELIGIBLE";
            } else if (chaptersComplete
                    && results.stream().allMatch(result -> result.getFinalGradePercent() == null)) {
                certificateStatus = "CHAPTERS_COMPLETE_TESTS_PENDING";
            } else {
                certificateStatus = "IN_PROGRESS";
            }

            List<AdminPerformanceResponse.CourseResultSummary> summaries = results.stream()
                    .map(result -> AdminPerformanceResponse.CourseResultSummary.builder()
                            .courseId(result.getCourseId())
                            .courseTitle(result.getCourseTitle())
                            .trainerName(result.getTrainerName())
                            .chaptersTotal(result.getChaptersTotal())
                            .chaptersCompleted(result.getChaptersCompleted())
                            .chaptersComplete(result.isChaptersComplete())
                            .quizAveragePercent(result.getQuizAveragePercent())
                            .examBestPercent(result.getExamBestPercent())
                            .finalGradePercent(result.getFinalGradePercent())
                            .passed(result.isPassed())
                            .eligible(result.isEligible())
                            .eligibilityReason(result.getEligibilityReasons().isEmpty()
                                    ? (result.isEligible() ? "ELIGIBLE" : "IN_PROGRESS")
                                    : String.join(",", result.getEligibilityReasons()))
                            .certificateIssued(result.getCertificate() != null)
                            .certificateSerial(result.getCertificate() == null
                                    ? null
                                    : result.getCertificate().getSerial())
                            .certificateOverride(result.getCertificate() != null
                                    && result.getCertificate().isIssuedByOverride())
                            .build())
                    .toList();

            rows.add(AdminPerformanceResponse.StudentPerformance.builder()
                    .id(learner.getId())
                    .name(displayName(learner))
                    .email(learner.getEmail())
                    .accountType(learner.getAccountType().name())
                    .courses(enrollments.size())
                    .completedChapters(completed)
                    .totalChapters(total)
                    .progressPercent(percent)
                    .certificates(certificateCount)
                    .chaptersComplete(chaptersComplete)
                    .testsPassed(testsPassed)
                    .grade(grade)
                    .eligibility(eligibility)
                    .eligibilityReason(eligibilityReason)
                    .certificateIssued(certificateCount > 0)
                    .certificateEligible(eligibility)
                    .certificateStatus(certificateStatus)
                    .lastActivityAt(lastActivity)
                    .results(summaries)
                    .build());
        }

        return rows.stream()
                .sorted(Comparator.comparing(
                                AdminPerformanceResponse.StudentPerformance::getProgressPercent)
                        .reversed()
                        .thenComparing(AdminPerformanceResponse.StudentPerformance::getName,
                                String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private String eligibilityReason(List<CourseResultResponse> results, boolean eligibility) {
        if (results.isEmpty()) {
            return "NO_COURSES";
        }
        if (results.size() == 1) {
            CourseResultResponse result = results.get(0);
            return result.getEligibilityReasons().isEmpty()
                    ? (result.isEligible() ? "ELIGIBLE" : "IN_PROGRESS")
                    : String.join(",", result.getEligibilityReasons());
        }
        return eligibility ? "ELIGIBLE" : "MULTIPLE_COURSES";
    }

    private List<AdminPerformanceResponse.TrainerPerformance> trainers() {
        List<AdminPerformanceResponse.TrainerPerformance> rows = new ArrayList<>();
        for (User trainer : userRepository.findByRole(Role.TRAINER)) {
            Long trainerId = trainer.getId();
            double average = ratingRepository.averageByTrainerId(trainerId);
            rows.add(AdminPerformanceResponse.TrainerPerformance.builder()
                    .id(trainerId)
                    .name(displayName(trainer))
                    .email(trainer.getEmail())
                    .courses(courseRepository.countByTrainerId(trainerId))
                    .approvedCourses(courseRepository.countByTrainerIdAndStatus(
                            trainerId, CourseStatus.APPROVED))
                    .learners(enrollmentRepository.countDistinctLearnersForTrainer(trainerId))
                    .averageRating(Math.round(average * 10.0) / 10.0)
                    .ratingCount(ratingRepository.countByTrainerId(trainerId))
                    .build());
        }

        return rows.stream()
                .sorted(Comparator
                        .comparingDouble(
                                AdminPerformanceResponse.TrainerPerformance::getAverageRating)
                        .reversed()
                        .thenComparing(Comparator.comparingLong(
                                AdminPerformanceResponse.TrainerPerformance::getRatingCount)
                                .reversed())
                        .thenComparing(AdminPerformanceResponse.TrainerPerformance::getName,
                                String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private String displayName(User user) {
        String first = user.getFirstName() == null ? "" : user.getFirstName().trim();
        String last = user.getLastName() == null ? "" : user.getLastName().trim();
        String full = (first + " " + last).trim();
        return full.isEmpty() ? user.getUsername() : full;
    }
}
