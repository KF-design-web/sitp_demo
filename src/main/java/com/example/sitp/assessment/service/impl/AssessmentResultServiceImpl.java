package com.example.sitp.assessment.service.impl;

import com.example.sitp.assessment.service.AssessmentResultService;
import com.example.sitp.assessment.service.AssessmentSettingsService;
import com.example.sitp.assessment.dto.CertificateResultRow;
import com.example.sitp.assessment.dto.CourseResultResponse;
import com.example.sitp.assessment.dto.CourseResultsResponse;
import com.example.sitp.assessment.dto.ExamAttemptRow;
import com.example.sitp.assessment.dto.LearnerResultsResponse;
import com.example.sitp.assessment.dto.QuizResultRow;
import com.example.sitp.assessment.model.AssessmentGrantKind;
import com.example.sitp.assessment.model.AssessmentSettings;
import com.example.sitp.assessment.repository.AssessmentGrantRepository;
import com.example.sitp.certificate.model.Certificate;
import com.example.sitp.certificate.repository.CertificateRepository;
import com.example.sitp.course.model.Chapter;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.repository.ChapterRepository;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.exam.model.Exam;
import com.example.sitp.exam.model.ExamAttempt;
import com.example.sitp.exam.model.ExamAttemptStatus;
import com.example.sitp.exam.repository.ExamAttemptRepository;
import com.example.sitp.exam.repository.ExamRepository;
import com.example.sitp.progress.model.ProgressStatus;
import com.example.sitp.progress.repository.ChapterProgressRepository;
import com.example.sitp.progress.repository.EnrollmentRepository;
import com.example.sitp.quiz.model.Quiz;
import com.example.sitp.quiz.model.QuizAttempt;
import com.example.sitp.quiz.repository.QuizAttemptRepository;
import com.example.sitp.quiz.repository.QuizQuestionRepository;
import com.example.sitp.quiz.repository.QuizRepository;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class AssessmentResultServiceImpl implements AssessmentResultService {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final ChapterRepository chapterRepository;
    private final ChapterProgressRepository progressRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final QuizRepository quizRepository;
    private final QuizQuestionRepository questionRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final ExamRepository examRepository;
    private final ExamAttemptRepository examAttemptRepository;
    private final CertificateRepository certificateRepository;
    private final AssessmentGrantRepository grantRepository;
    private final AssessmentSettingsService settingsService;

    public AssessmentResultServiceImpl(UserRepository userRepository,
                                   CourseRepository courseRepository,
                                   ChapterRepository chapterRepository,
                                   ChapterProgressRepository progressRepository,
                                   EnrollmentRepository enrollmentRepository,
                                   QuizRepository quizRepository,
                                   QuizQuestionRepository questionRepository,
                                   QuizAttemptRepository quizAttemptRepository,
                                   ExamRepository examRepository,
                                   ExamAttemptRepository examAttemptRepository,
                                   CertificateRepository certificateRepository,
                                   AssessmentGrantRepository grantRepository,
                                   AssessmentSettingsService settingsService) {
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.chapterRepository = chapterRepository;
        this.progressRepository = progressRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.examRepository = examRepository;
        this.examAttemptRepository = examAttemptRepository;
        this.certificateRepository = certificateRepository;
        this.grantRepository = grantRepository;
        this.settingsService = settingsService;
    }

    @Transactional(readOnly = true)
    public CourseResultResponse result(Long learnerId, Long courseId) {
        User learner = userRepository.findById(learnerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No such learner."));
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No such course."));
        return build(learner, course, settingsService.current());
    }

    @Transactional(readOnly = true)
    public LearnerResultsResponse learnerResults(Long learnerId) {
        User learner = userRepository.findById(learnerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No such learner."));
        List<CourseResultResponse> results = enrollmentRepository.findByUserId(learnerId).stream()
                .map(enrollment -> build(learner, enrollment.getCourse(), settingsService.current()))
                .toList();
        return LearnerResultsResponse.builder()
                .learnerId(learner.getId())
                .learnerName(displayName(learner))
                .learnerEmail(learner.getEmail())
                .accountType(learner.getAccountType().name())
                .results(results)
                .build();
    }

    @Transactional(readOnly = true)
    public CourseResultsResponse courseResults(Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No such course."));
        AssessmentSettings settings = settingsService.current();
        List<CourseResultResponse> rows = enrollmentRepository.findByCourseId(courseId).stream()
                .map(enrollment -> build(enrollment.getUser(), course, settings))
                .sorted(Comparator.comparing(CourseResultResponse::getLearnerName,
                        String.CASE_INSENSITIVE_ORDER))
                .toList();
        return CourseResultsResponse.builder()
                .courseId(course.getId())
                .courseTitle(course.getTitle())
                .trainerName(course.getTrainer() == null ? null : displayName(course.getTrainer()))
                .learners(rows)
                .build();
    }

    private CourseResultResponse build(User learner, Course course, AssessmentSettings settings) {
        List<Chapter> chapters = chapterRepository.findByCourseIdOrderByPositionAsc(course.getId());
        int completed = (int) progressRepository.countByUserIdAndChapterCourseIdAndStatus(
                learner.getId(), course.getId(), ProgressStatus.COMPLETED);
        boolean chaptersComplete = !chapters.isEmpty() && completed >= chapters.size();

        List<QuizResultRow> quizRows = new ArrayList<>();
        List<Integer> gradedScores = new ArrayList<>();
        int gradedQuizCount = 0;
        for (Chapter chapter : chapters) {
            Quiz quiz = quizRepository.findByChapterId(chapter.getId()).orElse(null);
            if (quiz == null) {
                continue;
            }
            List<QuizAttempt> attempts = quizAttemptRepository
                    .findByUserIdAndQuizIdOrderBySubmittedAtAsc(learner.getId(), quiz.getId());
            QuizAttempt graded = gradedAttempt(attempts);
            Integer gradedScore = graded == null ? null : graded.getScorePercent();
            if (gradedScore != null) {
                gradedQuizCount++;
            }
            gradedScores.add(gradedScore == null ? 0 : gradedScore);
            Integer practiceBest = attempts.stream()
                    .filter(attempt -> !attempt.isGraded())
                    .map(QuizAttempt::getScorePercent)
                    .max(Integer::compareTo)
                    .orElse(null);
            boolean granted = grantRepository
                    .countByLearnerIdAndQuizIdAndKindAndConsumedAtIsNull(
                            learner.getId(), quiz.getId(),
                            AssessmentGrantKind.QUIZ_GRADED_RETAKE) > 0;
            quizRows.add(QuizResultRow.builder()
                    .chapterId(chapter.getId())
                    .chapterTitle(chapter.getTitle())
                    .chapterPosition(chapter.getPosition() == null ? 0 : chapter.getPosition())
                    .quizId(quiz.getId())
                    .quizTitle(quiz.getTitle())
                    .passPercent(quiz.getPassPercent())
                    .questionCount(questionRepository.findByQuizIdOrderByPositionAsc(quiz.getId()).size())
                    .gradedScorePercent(gradedScore)
                    .gradedPassed(graded == null ? null : graded.isPassed())
                    .gradedAttemptId(graded == null ? null : graded.getId())
                    .gradedAt(graded == null ? null : graded.getSubmittedAt())
                    .practiceBestPercent(practiceBest)
                    .attemptCount(attempts.size())
                    .grantedRetakeAvailable(granted)
                    .build());
        }

        Double quizAverage = gradedScores.isEmpty()
                ? null
                : round1(gradedScores.stream().mapToInt(Integer::intValue).average().orElse(0));

        Exam exam = examRepository.findByCourseId(course.getId()).orElse(null);
        List<ExamAttemptRow> examRows = new ArrayList<>();
        Double examBest = null;
        Boolean examPassed = null;
        int examAttemptsUsed = 0;
        boolean extraAttemptGranted = false;
        if (exam != null) {
            List<ExamAttempt> attempts = examAttemptRepository
                    .findByExamIdAndUserIdOrderByAttemptNumberAsc(exam.getId(), learner.getId());
            for (ExamAttempt attempt : attempts) {
                boolean settled = attempt.getStatus() != ExamAttemptStatus.IN_PROGRESS;
                if (settled) {
                    examAttemptsUsed++;
                    examBest = examBest == null
                            ? attempt.getScorePercent()
                            : Math.max(examBest, attempt.getScorePercent());
                }
                examRows.add(ExamAttemptRow.builder()
                        .id(attempt.getId())
                        .attemptNumber(attempt.getAttemptNumber())
                        .cycleNumber(attempt.getCycleNumber())
                        .status(attempt.getStatus().name())
                        .scorePercent(attempt.getScorePercent())
                        .passed(attempt.isPassed())
                        .late(attempt.isLate())
                        .startedAt(attempt.getStartedAt())
                        .submittedAt(attempt.getSubmittedAt())
                        .build());
            }
            examPassed = examBest == null ? null : examBest >= exam.getPassPercent();
            extraAttemptGranted = grantRepository
                    .countByLearnerIdAndExamIdAndKindAndConsumedAtIsNull(
                            learner.getId(), exam.getId(),
                            AssessmentGrantKind.EXAM_EXTRA_ATTEMPT) > 0;
        }

        Double finalGrade = finalGrade(quizAverage, exam, examBest, settings);
        boolean passed = finalGrade != null
                && finalGrade >= settings.getPassGradePercent()
                && (exam == null || Boolean.TRUE.equals(examPassed));
        boolean eligible = chaptersComplete
                && finalGrade != null
                && finalGrade >= settings.getCertificateThresholdPercent()
                && (exam == null || Boolean.TRUE.equals(examPassed));

        List<String> reasons = new ArrayList<>();
        if (!chaptersComplete) {
            reasons.add("CHAPTERS_INCOMPLETE");
        }
        if (exam != null && examBest == null) {
            reasons.add("FINAL_EXAM_NOT_TAKEN");
        } else if (exam != null && !Boolean.TRUE.equals(examPassed)) {
            reasons.add("EXAM_NOT_PASSED");
        }
        if (finalGrade == null && !(exam != null && examBest == null)) {
            reasons.add("NO_FINAL_GRADE");
        } else if (finalGrade != null && finalGrade < settings.getCertificateThresholdPercent()) {
            reasons.add("GRADE_BELOW_THRESHOLD");
        }
        if (quizAverage == null && exam == null) {
            reasons.add("NO_ASSESSMENTS");
        }

        Certificate certificate = certificateRepository
                .findByHolderIdAndCourseId(learner.getId(), course.getId())
                .orElse(null);

        return CourseResultResponse.builder()
                .courseId(course.getId())
                .courseTitle(course.getTitle())
                .courseStatus(course.effectiveStatus().name())
                .trainerName(course.getTrainer() == null ? null : displayName(course.getTrainer()))
                .learnerId(learner.getId())
                .learnerName(displayName(learner))
                .learnerEmail(learner.getEmail())
                .chaptersTotal(chapters.size())
                .chaptersCompleted(completed)
                .chaptersComplete(chaptersComplete)
                .quizCount(gradedScores.size())
                .gradedQuizCount(gradedQuizCount)
                .quizAveragePercent(quizAverage)
                .examExists(exam != null)
                .examId(exam == null ? null : exam.getId())
                .examBestPercent(examBest)
                .examPassed(examPassed)
                .examAttemptsUsed(examAttemptsUsed)
                .examAttemptsMax(exam == null ? 0 : exam.getMaxAttempts())
                .extraAttemptGranted(extraAttemptGranted)
                .finalGradePercent(finalGrade)
                .passed(passed)
                .eligible(eligible)
                .eligibilityReasons(reasons)
                .quizzes(quizRows)
                .examAttempts(examRows)
                .certificate(certificate == null ? null : CertificateResultRow.builder()
                        .id(certificate.getId())
                        .serial(certificate.getSerial())
                        .issuedAt(certificate.getIssuedAt())
                        .issuedByOverride(certificate.isIssuedByOverride())
                        .overrideReason(certificate.getOverrideReason())
                        .finalGradePercent(certificate.getFinalGradePercent())
                        .examPercent(certificate.getExamPercent())
                        .quizAveragePercent(certificate.getQuizAveragePercent())
                        .requirementPercent(certificate.getRequirementPercent())
                        .build())
                .quizWeightPercent(settings.getQuizWeightPercent())
                .examWeightPercent(settings.getExamWeightPercent())
                .passGradePercent(settings.getPassGradePercent())
                .certificateThresholdPercent(settings.getCertificateThresholdPercent())
                .generatedAt(LocalDateTime.now())
                .build();
    }

    private QuizAttempt gradedAttempt(List<QuizAttempt> attempts) {
        QuizAttempt graded = attempts.stream()
                .filter(attempt -> attempt.isGraded() && attempt.getSupersededAt() == null)
                .findFirst()
                .orElse(null);
        if (graded == null) {
            graded = attempts.stream()
                    .filter(QuizAttempt::isGraded)
                    .findFirst()
                    .orElse(null);
        }
        if (graded == null && !attempts.isEmpty()) {
            graded = attempts.get(0);
        }
        return graded;
    }

    private Double finalGrade(Double quizAverage, Exam exam, Double examBest,
                              AssessmentSettings settings) {
        if (quizAverage == null && exam == null) {
            return null;
        }
        if (exam == null) {
            return quizAverage;
        }
        if (examBest == null) {
            return null;
        }
        if (quizAverage == null) {
            return examBest;
        }
        double weighted = (settings.getQuizWeightPercent() * quizAverage
                + settings.getExamWeightPercent() * examBest) / 100.0;
        return round1(weighted);
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private String displayName(User user) {
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();
        return name.isEmpty() ? user.getUsername() : name;
    }
}
