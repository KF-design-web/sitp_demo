package com.example.sitp.assessment;

import com.example.sitp.access.model.RedeemableCode;
import com.example.sitp.access.model.RedeemableCodeStatus;
import com.example.sitp.access.repository.RedeemableCodeRepository;
import com.example.sitp.access.repository.SessionRepository;
import com.example.sitp.assessment.repository.AssessmentGrantRepository;
import com.example.sitp.assessment.repository.AssessmentSettingsRepository;
import com.example.sitp.certificate.repository.CertificateRepository;
import com.example.sitp.course.model.Audience;
import com.example.sitp.course.model.Chapter;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.ChapterNoteRepository;
import com.example.sitp.course.repository.ChapterRepository;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.course.repository.CourseReviewLogRepository;
import com.example.sitp.notification.repository.NotificationRepository;
import com.example.sitp.payment.repository.PaymentProofRepository;
import com.example.sitp.progress.model.ChapterProgress;
import com.example.sitp.progress.model.Enrollment;
import com.example.sitp.progress.model.ProgressStatus;
import com.example.sitp.progress.repository.ChapterProgressRepository;
import com.example.sitp.progress.repository.EnrollmentRepository;
import com.example.sitp.quiz.model.QuestionType;
import com.example.sitp.quiz.model.Quiz;
import com.example.sitp.quiz.model.QuizOption;
import com.example.sitp.quiz.model.QuizQuestion;
import com.example.sitp.quiz.repository.QuizAnswerRepository;
import com.example.sitp.quiz.repository.QuizAttemptRepository;
import com.example.sitp.quiz.repository.QuizOptionRepository;
import com.example.sitp.quiz.repository.QuizQuestionRepository;
import com.example.sitp.quiz.repository.QuizRepository;
import com.example.sitp.user.model.AccountType;
import com.example.sitp.user.model.Role;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class AssessmentMockMvcTest {

    private static final String FORM = "application/x-www-form-urlencoded";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AssessmentSettingsRepository settingsRepository;

    @Autowired
    private AssessmentGrantRepository grantRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private CertificateRepository certificateRepository;

    @Autowired
    private QuizAnswerRepository answerRepository;

    @Autowired
    private QuizAttemptRepository attemptRepository;

    @Autowired
    private QuizOptionRepository optionRepository;

    @Autowired
    private QuizQuestionRepository questionRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private ChapterProgressRepository progressRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private ChapterNoteRepository noteRepository;

    @Autowired
    private CourseReviewLogRepository reviewLogRepository;

    @Autowired
    private PaymentProofRepository paymentProofRepository;

    @Autowired
    private RedeemableCodeRepository codeRepository;

    @Autowired
    private SessionRepository sessionRepository;

    @Autowired
    private ChapterRepository chapterRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private void cleanTables() {
        notificationRepository.deleteAll();
        grantRepository.deleteAll();
        certificateRepository.deleteAll();
        settingsRepository.deleteAll();
        answerRepository.deleteAll();
        attemptRepository.deleteAll();
        optionRepository.deleteAll();
        questionRepository.deleteAll();
        quizRepository.deleteAll();
        progressRepository.deleteAll();
        enrollmentRepository.deleteAll();
        noteRepository.deleteAll();
        reviewLogRepository.deleteAll();
        paymentProofRepository.deleteAll();
        codeRepository.deleteAll();
        sessionRepository.deleteAll();
        chapterRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();
    }

    private User seedUser(String username, Role role) {
        return userRepository.save(User.builder()
                .email(username + "@mail.com")
                .username(username)
                .passwordHash(passwordEncoder.encode("password123"))
                .role(role)
                .accountType(AccountType.OUTSIDER)
                .firstName("Test")
                .lastName("User")
                .enabled(true)
                .build());
    }

    private Course seedCourse(User trainer) {
        return courseRepository.save(Course.builder()
                .title("Freight Basics")
                .description("About freight")
                .targetAudience(Audience.OUTSIDER)
                .price(new BigDecimal("49.90"))
                .trainer(trainer)
                .status(CourseStatus.APPROVED)
                .build());
    }

    private Chapter seedChapter(Course course) {
        return chapterRepository.save(Chapter.builder()
                .title("First step")
                .position(1)
                .course(course)
                .build());
    }

    private Quiz seedQuizContent(Chapter chapter) {
        Quiz quiz = quizRepository.save(Quiz.builder()
                .chapter(chapter)
                .title("Freight check")
                .passPercent(70)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build());
        QuizQuestion question = questionRepository.save(QuizQuestion.builder()
                .quiz(quiz)
                .prompt("What moves the freight?")
                .type(QuestionType.SINGLE_CHOICE)
                .position(1)
                .build());
        optionRepository.save(QuizOption.builder()
                .question(question)
                .text("A truck")
                .correct(true)
                .position(1)
                .build());
        optionRepository.save(QuizOption.builder()
                .question(question)
                .text("A cloud")
                .correct(false)
                .position(2)
                .build());
        return quiz;
    }

    private Quiz seedQuiz(Chapter chapter, User learner) {
        Quiz quiz = seedQuizContent(chapter);
        enrollmentRepository.save(Enrollment.builder()
                .user(learner)
                .course(chapter.getCourse())
                .grantedAt(LocalDateTime.now())
                .build());
        codeRepository.save(RedeemableCode.builder()
                .code("GRANT-" + chapter.getCourse().getId() + "-" + learner.getId())
                .course(chapter.getCourse())
                .claimant(learner)
                .status(RedeemableCodeStatus.ACTIVE)
                .redeemedAt(LocalDateTime.now())
                .build());
        progressRepository.save(ChapterProgress.builder()
                .user(learner)
                .chapter(chapter)
                .status(ProgressStatus.COMPLETED)
                .positionSeconds(60)
                .lastWatchedAt(LocalDateTime.now())
                .build());
        return quiz;
    }

    private jakarta.servlet.http.Cookie login(String email) throws Exception {
        String setCookie = mockMvc.perform(post("/api/auth/login")
                        .contentType(FORM)
                        .param("email", email)
                        .param("password", "password123")
                        .param("captchaToken", "test-token"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getHeader("Set-Cookie");
        String[] parts = setCookie.split(";", 2)[0].split("=", 2);
        return new jakarta.servlet.http.Cookie(parts[0], parts[1]);
    }

    private QuizOption correctOption(Quiz quiz) {
        return optionRepository.findByQuestionIdOrderByPositionAsc(
                        questionRepository.findByQuizIdOrderByPositionAsc(quiz.getId()).get(0).getId())
                .stream()
                .filter(QuizOption::isCorrect)
                .findFirst()
                .orElseThrow();
    }

    private QuizOption wrongOption(Quiz quiz) {
        return optionRepository.findByQuestionIdOrderByPositionAsc(
                        questionRepository.findByQuizIdOrderByPositionAsc(quiz.getId()).get(0).getId())
                .stream()
                .filter(option -> !option.isCorrect())
                .findFirst()
                .orElseThrow();
    }

    private Long questionId(Quiz quiz) {
        return questionRepository.findByQuizIdOrderByPositionAsc(quiz.getId()).get(0).getId();
    }

    @Test
    void settings_areReadableByTheBoss_andTheWeightsMustAddUp() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS);
        jakarta.servlet.http.Cookie boss = login("boss@mail.com");

        mockMvc.perform(get("/api/admin/assessment-settings").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quizWeightPercent").value(40))
                .andExpect(jsonPath("$.examWeightPercent").value(60))
                .andExpect(jsonPath("$.certificateThresholdPercent").value(70));

        mockMvc.perform(put("/api/admin/assessment-settings")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("quizWeightPercent", "50")
                        .param("examWeightPercent", "40"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/admin/assessment-settings")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("quizWeightPercent", "50")
                        .param("examWeightPercent", "50")
                        .param("passGradePercent", "65")
                        .param("examPassPercent", "60")
                        .param("examQuestionCount", "10")
                        .param("examMaxAttempts", "3")
                        .param("examCooldownDays", "2")
                        .param("examTimeLimitMinutes", "45")
                        .param("certificateThresholdPercent", "80"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quizWeightPercent").value(50))
                .andExpect(jsonPath("$.certificateThresholdPercent").value(80));

        mockMvc.perform(get("/api/admin/assessment-settings").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.examQuestionCount").value(10))
                .andExpect(jsonPath("$.updatedByName").value("Test User"));
    }

    @Test
    void quizGrading_usesTheFirstAttempt_thenAGrantedRetake_andNotifiesTheBoss() throws Exception {
        cleanTables();
        User bossUser = seedUser("boss", Role.BOSS);
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer);
        Chapter chapter = seedChapter(course);
        Quiz quiz = seedQuiz(chapter, learner);
        jakarta.servlet.http.Cookie boss = login("boss@mail.com");
        jakarta.servlet.http.Cookie trainerCookie = login("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = login("learner@mail.com");

        mockMvc.perform(post("/api/chapters/" + chapter.getId() + "/quiz/submit")
                        .cookie(learnerCookie)
                        .contentType(FORM)
                        .param("answers[0].questionId", String.valueOf(questionId(quiz)))
                        .param("answers[0].optionIds[0]", String.valueOf(correctOption(quiz).getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.graded").value(true))
                .andExpect(jsonPath("$.scorePercent").value(100));

        mockMvc.perform(post("/api/chapters/" + chapter.getId() + "/quiz/submit")
                        .cookie(learnerCookie)
                        .contentType(FORM)
                        .param("answers[0].questionId", String.valueOf(questionId(quiz)))
                        .param("answers[0].optionIds[0]", String.valueOf(wrongOption(quiz).getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.graded").value(false))
                .andExpect(jsonPath("$.scorePercent").value(0));

        mockMvc.perform(get("/api/notifications/unread-count").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unread").value(1));

        mockMvc.perform(get("/api/courses/" + course.getId() + "/results/mine")
                        .cookie(learnerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quizAveragePercent").value(100.0))
                .andExpect(jsonPath("$.finalGradePercent").value(100.0))
                .andExpect(jsonPath("$.eligible").value(true))
                .andExpect(jsonPath("$.quizzes[0].gradedScorePercent").value(100))
                .andExpect(jsonPath("$.quizzes[0].practiceBestPercent").value(0))
                .andExpect(jsonPath("$.quizzes[0].attemptCount").value(2));

        mockMvc.perform(post("/api/trainer/assessment-grants")
                        .cookie(trainerCookie)
                        .contentType(FORM)
                        .param("learnerId", String.valueOf(learner.getId()))
                        .param("courseId", String.valueOf(course.getId()))
                        .param("kind", "QUIZ_GRADED_RETAKE")
                        .param("quizId", String.valueOf(quiz.getId()))
                        .param("reason", "The first attempt had a connection drop"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("QUIZ_GRADED_RETAKE"))
                .andExpect(jsonPath("$.reason").value("The first attempt had a connection drop"));

        mockMvc.perform(get("/api/courses/" + course.getId() + "/results/mine")
                        .cookie(learnerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quizzes[0].grantedRetakeAvailable").value(true));

        mockMvc.perform(post("/api/chapters/" + chapter.getId() + "/quiz/submit")
                        .cookie(learnerCookie)
                        .contentType(FORM)
                        .param("answers[0].questionId", String.valueOf(questionId(quiz)))
                        .param("answers[0].optionIds[0]", String.valueOf(correctOption(quiz).getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.graded").value(true));

        mockMvc.perform(get("/api/courses/" + course.getId() + "/results/mine")
                        .cookie(learnerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quizzes[0].gradedScorePercent").value(100))
                .andExpect(jsonPath("$.quizzes[0].attemptCount").value(3))
                .andExpect(jsonPath("$.quizzes[0].grantedRetakeAvailable").value(false));

        mockMvc.perform(get("/api/notifications/unread-count").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unread").value(3));

        mockMvc.perform(get("/api/notifications").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(3));
    }

    @Test
    void unattemptedQuizzes_countAsZero_andNoExamCoursesCanBeEligibleOnTheAverage()
            throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer);
        Chapter first = seedChapter(course);
        Quiz firstQuiz = seedQuiz(first, learner);
        Chapter second = chapterRepository.save(Chapter.builder()
                .title("Second step")
                .position(2)
                .course(course)
                .build());
        Quiz secondQuiz = seedQuizContent(second);
        progressRepository.save(ChapterProgress.builder()
                .user(learner)
                .chapter(second)
                .status(ProgressStatus.COMPLETED)
                .positionSeconds(60)
                .lastWatchedAt(LocalDateTime.now())
                .build());
        jakarta.servlet.http.Cookie learnerCookie = login("learner@mail.com");

        mockMvc.perform(post("/api/chapters/" + first.getId() + "/quiz/submit")
                        .cookie(learnerCookie)
                        .contentType(FORM)
                        .param("answers[0].questionId", String.valueOf(questionId(firstQuiz)))
                        .param("answers[0].optionIds[0]", String.valueOf(correctOption(firstQuiz).getId())))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/courses/" + course.getId() + "/results/mine")
                        .cookie(learnerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chaptersComplete").value(true))
                .andExpect(jsonPath("$.quizCount").value(2))
                .andExpect(jsonPath("$.gradedQuizCount").value(1))
                .andExpect(jsonPath("$.quizAveragePercent").value(50.0))
                .andExpect(jsonPath("$.finalGradePercent").value(50.0))
                .andExpect(jsonPath("$.examExists").value(false))
                .andExpect(jsonPath("$.eligible").value(false))
                .andExpect(jsonPath("$.eligibilityReasons[0]").value("GRADE_BELOW_THRESHOLD"));

        mockMvc.perform(post("/api/chapters/" + second.getId() + "/quiz/submit")
                        .cookie(learnerCookie)
                        .contentType(FORM)
                        .param("answers[0].questionId", String.valueOf(questionId(secondQuiz)))
                        .param("answers[0].optionIds[0]",
                                String.valueOf(correctOption(secondQuiz).getId())))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/courses/" + course.getId() + "/results/mine")
                        .cookie(learnerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quizAveragePercent").value(100.0))
                .andExpect(jsonPath("$.finalGradePercent").value(100.0))
                .andExpect(jsonPath("$.examExists").value(false))
                .andExpect(jsonPath("$.eligible").value(true))
                .andExpect(jsonPath("$.eligibilityReasons.length()").value(0));
    }

    @Test
    void resultsAndNotifications_areScopedToTheOwningTrainerAndTheBoss() throws Exception {
        cleanTables();
        User bossUser = seedUser("boss", Role.BOSS);
        User trainer = seedUser("trainer", Role.TRAINER);
        seedUser("othertrainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        seedUser("stranger", Role.TRAINEE);
        Course course = seedCourse(trainer);
        Chapter chapter = seedChapter(course);
        Quiz quiz = seedQuiz(chapter, learner);
        jakarta.servlet.http.Cookie boss = login("boss@mail.com");
        jakarta.servlet.http.Cookie trainerCookie = login("trainer@mail.com");
        jakarta.servlet.http.Cookie otherTrainer = login("othertrainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = login("learner@mail.com");
        jakarta.servlet.http.Cookie stranger = login("stranger@mail.com");

        mockMvc.perform(post("/api/chapters/" + chapter.getId() + "/quiz/submit")
                        .cookie(learnerCookie)
                        .contentType(FORM)
                        .param("answers[0].questionId", String.valueOf(questionId(quiz)))
                        .param("answers[0].optionIds[0]", String.valueOf(correctOption(quiz).getId())))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/trainer/courses/" + course.getId() + "/results")
                        .cookie(trainerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.learners.length()").value(1))
                .andExpect(jsonPath("$.learners[0].quizAveragePercent").value(100.0));

        mockMvc.perform(get("/api/trainer/courses/" + course.getId() + "/results")
                        .cookie(otherTrainer))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/performance/learners/" + learner.getId() + "/results")
                        .cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(1))
                .andExpect(jsonPath("$.results[0].courseId").value(course.getId()));

        mockMvc.perform(get("/api/admin/performance/learners/" + learner.getId() + "/results")
                        .cookie(trainerCookie))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/performance/courses/" + course.getId() + "/results")
                        .cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.learners.length()").value(1));

        mockMvc.perform(get("/api/courses/" + course.getId() + "/results/mine")
                        .cookie(stranger))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/notifications/unread-count").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unread").value(1));
        mockMvc.perform(get("/api/notifications/unread-count").cookie(trainerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unread").value(1));
        mockMvc.perform(get("/api/notifications/unread-count").cookie(learnerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unread").value(0));

        mockMvc.perform(get("/api/notifications").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].type").value("QUIZ_SUBMITTED"));

        Long bossNotificationId = notificationRepository.findAll().stream()
                .filter(notification -> notification.getRecipient().getId().equals(bossUser.getId()))
                .findFirst()
                .orElseThrow()
                .getId();

        mockMvc.perform(post("/api/notifications/" + bossNotificationId + "/read")
                        .cookie(trainerCookie))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/notifications/" + bossNotificationId + "/read")
                        .cookie(boss))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/notifications/unread-count").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unread").value(0));

        mockMvc.perform(post("/api/trainer/assessment-grants")
                        .cookie(otherTrainer)
                        .contentType(FORM)
                        .param("learnerId", String.valueOf(learner.getId()))
                        .param("courseId", String.valueOf(course.getId()))
                        .param("kind", "QUIZ_GRADED_RETAKE")
                        .param("quizId", String.valueOf(quiz.getId()))
                        .param("reason", "Connection dropped"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/trainer/assessment-grants")
                        .cookie(trainerCookie)
                        .contentType(FORM)
                        .param("learnerId", String.valueOf(learner.getId()))
                        .param("courseId", String.valueOf(course.getId()))
                        .param("kind", "QUIZ_GRADED_RETAKE")
                        .param("quizId", String.valueOf(quiz.getId()))
                        .param("reason", "  "))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/admin/assessment-grants")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("learnerId", String.valueOf(learner.getId()))
                        .param("courseId", String.valueOf(course.getId()))
                        .param("kind", "QUIZ_GRADED_RETAKE")
                        .param("quizId", String.valueOf(quiz.getId()))
                        .param("reason", "Connection dropped"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("QUIZ_GRADED_RETAKE"));
    }
}
