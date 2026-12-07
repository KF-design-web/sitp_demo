package com.example.sitp.assessment.service.impl;

import com.example.sitp.assessment.service.AssessmentGrantService;
import com.example.sitp.activity.model.ActivityAction;
import com.example.sitp.activity.model.ActivityTargetType;
import com.example.sitp.activity.service.ActivityLogger;
import com.example.sitp.assessment.dto.AssessmentGrantRequest;
import com.example.sitp.assessment.dto.AssessmentGrantResponse;
import com.example.sitp.assessment.model.AssessmentGrant;
import com.example.sitp.assessment.model.AssessmentGrantKind;
import com.example.sitp.assessment.repository.AssessmentGrantRepository;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.course.service.CourseService;
import com.example.sitp.exam.model.Exam;
import com.example.sitp.exam.repository.ExamRepository;
import com.example.sitp.notification.model.NotificationType;
import com.example.sitp.notification.service.NotificationPublisher;
import com.example.sitp.progress.repository.EnrollmentRepository;
import com.example.sitp.quiz.model.Quiz;
import com.example.sitp.quiz.repository.QuizRepository;
import com.example.sitp.user.model.Role;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class AssessmentGrantServiceImpl implements AssessmentGrantService {

    private final AssessmentGrantRepository grantRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final CourseService courseService;
    private final QuizRepository quizRepository;
    private final ExamRepository examRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ActivityLogger activityLogger;
    private final NotificationPublisher notificationPublisher;

    public AssessmentGrantServiceImpl(AssessmentGrantRepository grantRepository,
                                  UserRepository userRepository,
                                  CourseRepository courseRepository,
                                  CourseService courseService,
                                  QuizRepository quizRepository,
                                  ExamRepository examRepository,
                                  EnrollmentRepository enrollmentRepository,
                                  ActivityLogger activityLogger,
                                  NotificationPublisher notificationPublisher) {
        this.grantRepository = grantRepository;
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.courseService = courseService;
        this.quizRepository = quizRepository;
        this.examRepository = examRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.activityLogger = activityLogger;
        this.notificationPublisher = notificationPublisher;
    }

    @Transactional
    public AssessmentGrantResponse grantAsTrainer(Long actorId, AssessmentGrantRequest request) {
        Course course = courseService.getCourseForTrainer(request.getCourseId(), actorId);
        return grant(actorId, course, request, false);
    }

    @Transactional
    public AssessmentGrantResponse grantAsAdmin(Long actorId, AssessmentGrantRequest request) {
        Course course = courseRepository.findById(request.getCourseId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No such course."));
        return grant(actorId, course, request, true);
    }

    private AssessmentGrantResponse grant(Long actorId, Course course,
                                          AssessmentGrantRequest request, boolean admin) {
        if (request.getLearnerId() == null) {
            throw bad("Choose a learner.");
        }
        User learner = userRepository.findById(request.getLearnerId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No such learner."));
        if (learner.getRole() != Role.TRAINEE) {
            throw bad("Only a learner can receive an assessment grant.");
        }
        if (enrollmentRepository.findByUserIdAndCourseId(learner.getId(), course.getId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This learner is not enrolled in the course.");
        }
        String reason = request.getReason() == null ? "" : request.getReason().trim();
        if (reason.isEmpty()) {
            throw bad("Give the learner a reason for the grant.");
        }
        if (reason.length() > 500) {
            throw bad("Keep the grant reason under 500 characters.");
        }

        AssessmentGrantKind kind;
        try {
            kind = AssessmentGrantKind.valueOf(request.getKind());
        } catch (RuntimeException exception) {
            throw bad("Choose a quiz retake or an exam extra attempt.");
        }

        AssessmentGrant grant = AssessmentGrant.builder()
                .learner(learner)
                .course(course)
                .kind(kind)
                .grantedBy(userRepository.getReferenceById(actorId))
                .grantedAt(LocalDateTime.now())
                .reason(reason)
                .build();

        ActivityAction action;
        ActivityTargetType targetType;
        Long targetId;
        String targetLabel;
        NotificationType notificationType;
        Long chapterId = null;

        if (kind == AssessmentGrantKind.QUIZ_GRADED_RETAKE) {
            if (request.getQuizId() == null) {
                throw bad("Choose the quiz to reopen.");
            }
            Quiz quiz = quizRepository.findById(request.getQuizId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "No such quiz."));
            if (!quiz.getChapter().getCourse().getId().equals(course.getId())) {
                throw bad("That quiz is not part of this course.");
            }
            if (!admin && grantRepository
                    .countByLearnerIdAndQuizIdAndKindAndConsumedAtIsNull(
                            learner.getId(), quiz.getId(), kind) > 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "This learner already has a waiting quiz retake.");
            }
            grant.setQuiz(quiz);
            chapterId = quiz.getChapter().getId();
            action = ActivityAction.QUIZ_RETAKE_GRANTED;
            targetType = ActivityTargetType.QUIZ;
            targetId = quiz.getId();
            targetLabel = quiz.getTitle();
            notificationType = NotificationType.QUIZ_RETAKE_GRANTED;
        } else {
            if (request.getExamId() == null) {
                throw bad("Choose the final exam.");
            }
            Exam exam = examRepository.findById(request.getExamId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "No such final exam."));
            if (!exam.getCourse().getId().equals(course.getId())) {
                throw bad("That final exam is not part of this course.");
            }
            if (!admin && grantRepository
                    .countByLearnerIdAndExamIdAndKindAndConsumedAtIsNull(
                            learner.getId(), exam.getId(), kind) > 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "This learner already has a waiting extra exam attempt.");
            }
            grant.setExam(exam);
            action = ActivityAction.EXAM_RETAKE_GRANTED;
            targetType = ActivityTargetType.EXAM;
            targetId = exam.getId();
            targetLabel = exam.getTitle();
            notificationType = NotificationType.EXAM_RETAKE_GRANTED;
        }

        AssessmentGrant saved = grantRepository.save(grant);
        String learnerName = displayName(learner);
        activityLogger.recordAs(actorId, action, targetType, targetId, targetLabel,
                learnerName + " - " + reason);
        notificationPublisher.publish(notificationType, learner.getId(), course.getId(),
                chapterId, null, null, null);
        return AssessmentGrantResponse.fromEntity(saved);
    }

    private String displayName(User user) {
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();
        return name.isEmpty() ? user.getUsername() : name;
    }

    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
