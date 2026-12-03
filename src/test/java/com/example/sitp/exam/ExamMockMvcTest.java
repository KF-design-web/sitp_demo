package com.example.sitp.exam;

import com.example.sitp.access.model.RedeemableCode;
import com.example.sitp.access.model.RedeemableCodeStatus;
import com.example.sitp.access.repository.RedeemableCodeRepository;
import com.example.sitp.access.repository.SessionRepository;
import com.example.sitp.assessment.repository.AssessmentGrantRepository;
import com.example.sitp.notification.repository.NotificationRepository;
import com.example.sitp.course.model.Audience;
import com.example.sitp.course.model.Chapter;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.ChapterNoteRepository;
import com.example.sitp.course.repository.ChapterRepository;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.course.repository.CourseReviewLogRepository;
import com.example.sitp.exam.model.Exam;
import com.example.sitp.exam.model.ExamAttempt;
import com.example.sitp.exam.model.ExamAttemptOption;
import com.example.sitp.exam.model.ExamAttemptQuestion;
import com.example.sitp.exam.model.ExamAttemptStatus;
import com.example.sitp.exam.model.ExamQuestion;
import com.example.sitp.exam.repository.ExamAnswerRepository;
import com.example.sitp.exam.repository.ExamAttemptOptionRepository;
import com.example.sitp.exam.repository.ExamAttemptQuestionRepository;
import com.example.sitp.exam.repository.ExamAttemptRepository;
import com.example.sitp.exam.repository.ExamOptionRepository;
import com.example.sitp.exam.repository.ExamQuestionRepository;
import com.example.sitp.exam.repository.ExamRepository;
import com.example.sitp.payment.repository.PaymentProofRepository;
import com.example.sitp.progress.model.Enrollment;
import com.example.sitp.progress.repository.EnrollmentRepository;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class ExamMockMvcTest {

    private static final String FORM = "application/x-www-form-urlencoded";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ExamRepository examRepository;

    @Autowired
    private AssessmentGrantRepository grantRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private ExamQuestionRepository examQuestionRepository;

    @Autowired
    private ExamOptionRepository examOptionRepository;

    @Autowired
    private ExamAttemptRepository attemptRepository;

    @Autowired
    private ExamAttemptQuestionRepository attemptQuestionRepository;

    @Autowired
    private ExamAttemptOptionRepository attemptOptionRepository;

    @Autowired
    private ExamAnswerRepository answerRepository;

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
        enrollmentRepository.deleteAll();
        answerRepository.deleteAll();
        attemptOptionRepository.deleteAll();
        attemptQuestionRepository.deleteAll();
        attemptRepository.deleteAll();
        examOptionRepository.deleteAll();
        examQuestionRepository.deleteAll();
        examRepository.deleteAll();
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

    private Course seedCourse(User trainer, CourseStatus status) {
        return courseRepository.save(Course.builder()
                .title("Freight Basics")
                .description("About freight")
                .targetAudience(Audience.OUTSIDER)
                .price(new BigDecimal("49.90"))
                .trainer(trainer)
                .status(status)
                .reviewNote(status == CourseStatus.REJECTED ? "Add an exam." : null)
                .build());
    }

    private Chapter seedChapter(Course course, String title, int position) {
        return chapterRepository.save(Chapter.builder()
                .title(title)
                .position(position)
                .course(course)
                .build());
    }

    private void grant(User learner, Course course) {
        codeRepository.save(RedeemableCode.builder()
                .code("GRANT-" + course.getId() + "-" + learner.getId())
                .course(course)
                .claimant(learner)
                .status(RedeemableCodeStatus.ACTIVE)
                .redeemedAt(LocalDateTime.now())
                .build());
    }

    private void approve(Course course) {
        course.setStatus(CourseStatus.APPROVED);
        course.setReviewNote(null);
        courseRepository.save(course);
    }

    private jakarta.servlet.http.Cookie loginAndGrabCookie(String email) throws Exception {
        String setCookie = mockMvc.perform(post("/api/auth/login")
                        .contentType(FORM)
                        .param("email", email)
                        .param("password", "password123")
                        .param("captchaToken", "test-token"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getHeader("Set-Cookie");
        String[] nameAndValue = setCookie.split(";", 2)[0].split("=", 2);
        return new jakarta.servlet.http.Cookie(nameAndValue[0], nameAndValue[1]);
    }

    private MockHttpServletRequestBuilder examSave(Long courseId,
                                                   String drawCount,
                                                   String passPercent,
                                                   String timeLimitMinutes,
                                                   String maxAttempts,
                                                   String cooldownDays,
                                                   boolean randomise) {
        return put("/api/trainer/courses/" + courseId + "/exam")
                .contentType(FORM)
                .param("title", "Final exam")
                .param("questionCount", drawCount)
                .param("passPercent", passPercent)
                .param("timeLimitMinutes", timeLimitMinutes)
                .param("maxAttempts", maxAttempts)
                .param("cooldownDays", cooldownDays)
                .param("randomise", String.valueOf(randomise));
    }

    private MockHttpServletRequestBuilder bankSave(Long courseId,
                                                   int bankSize,
                                                   int drawCount,
                                                   boolean randomise,
                                                   String prefix) {
        MockHttpServletRequestBuilder builder = examSave(
                courseId, String.valueOf(drawCount), "70", "60", "2", "7", randomise);
        for (int index = 0; index < bankSize; index++) {
            builder = builder
                    .param("questions[" + index + "].prompt", prefix + " question " + (index + 1))
                    .param("questions[" + index + "].type", "SINGLE_CHOICE")
                    .param("questions[" + index + "].options[0].text", prefix + " correct " + (index + 1))
                    .param("questions[" + index + "].options[0].correct", "true")
                    .param("questions[" + index + "].options[1].text", prefix + " wrong " + (index + 1))
                    .param("questions[" + index + "].options[1].correct", "false");
        }
        return builder;
    }

    private void saveBank(Long courseId,
                          int bankSize,
                          int drawCount,
                          boolean randomise,
                          String prefix,
                          jakarta.servlet.http.Cookie cookie) throws Exception {
        mockMvc.perform(bankSave(courseId, bankSize, drawCount, randomise, prefix).cookie(cookie))
                .andExpect(status().isOk());
    }

    private Long examId(Long courseId) {
        return examRepository.findByCourseId(courseId).orElseThrow().getId();
    }

    private ExamAttempt latestAttempt(Long courseId, Long learnerId) {
        List<ExamAttempt> attempts = attemptRepository
                .findByExamIdAndUserIdOrderByAttemptNumberAsc(examId(courseId), learnerId);
        return attempts.get(attempts.size() - 1);
    }

    private ExamAttempt start(Long courseId, User learner, jakarta.servlet.http.Cookie cookie) throws Exception {
        mockMvc.perform(post("/api/courses/" + courseId + "/exam/attempts").cookie(cookie))
                .andExpect(status().isOk());
        return latestAttempt(courseId, learner.getId());
    }

    private ResultActions submit(ExamAttempt attempt,
                                 jakarta.servlet.http.Cookie cookie,
                                 int correctCount) throws Exception {
        List<ExamAttemptQuestion> questions = attemptQuestionRepository
                .findByAttemptIdOrderByPositionAsc(attempt.getId());
        MockHttpServletRequestBuilder builder = post("/api/exam-attempts/" + attempt.getId() + "/submit")
                .cookie(cookie)
                .contentType(FORM);
        for (int index = 0; index < questions.size(); index++) {
            ExamAttemptQuestion question = questions.get(index);
            List<ExamAttemptOption> options = attemptOptionRepository
                    .findByAttemptQuestionIdOrderByPositionAsc(question.getId());
            Long selected = index < correctCount
                    ? options.stream().filter(ExamAttemptOption::isCorrect).findFirst().orElseThrow().getId()
                    : options.stream().filter(option -> !option.isCorrect()).findFirst().orElseThrow().getId();
            builder = builder
                    .param("answers[" + index + "].questionId", String.valueOf(question.getId()))
                    .param("answers[" + index + "].optionIds[0]", String.valueOf(selected));
        }
        return mockMvc.perform(builder);
    }

    private void autosaveAllCorrect(ExamAttempt attempt, jakarta.servlet.http.Cookie cookie) throws Exception {
        List<ExamAttemptQuestion> questions = attemptQuestionRepository
                .findByAttemptIdOrderByPositionAsc(attempt.getId());
        MockHttpServletRequestBuilder builder = post("/api/exam-attempts/" + attempt.getId() + "/autosave")
                .cookie(cookie)
                .contentType(FORM);
        for (int index = 0; index < questions.size(); index++) {
            ExamAttemptQuestion question = questions.get(index);
            Long correct = attemptOptionRepository
                    .findByAttemptQuestionIdOrderByPositionAsc(question.getId())
                    .stream()
                    .filter(ExamAttemptOption::isCorrect)
                    .findFirst()
                    .orElseThrow()
                    .getId();
            builder = builder
                    .param("answers[" + index + "].questionId", String.valueOf(question.getId()))
                    .param("answers[" + index + "].optionIds[0]", String.valueOf(correct));
        }
        mockMvc.perform(builder).andExpect(status().isNoContent());
    }

    private void expire(ExamAttempt attempt) {
        attempt.setExpiresAt(LocalDateTime.now().minusSeconds(61));
        attemptRepository.save(attempt);
    }

    @Test
    void trainerSavesTheBank_andTheLearnerStartsWithNoCorrectFlags() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        grant(learner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        saveBank(course.getId(), 30, 30, false, "Bank", trainerCookie);

        mockMvc.perform(get("/api/trainer/courses/" + course.getId() + "/exam").cookie(trainerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Final exam"))
                .andExpect(jsonPath("$.questions.length()").value(30))
                .andExpect(jsonPath("$.questions[0].options[0].correct").value(true))
                .andExpect(jsonPath("$.questions[0].options[1].correct").value(false))
                .andExpect(jsonPath("$.attemptCount").value(0));

        approve(course);

        mockMvc.perform(get("/api/courses/" + course.getId() + "/exam").cookie(learnerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Final exam"))
                .andExpect(jsonPath("$.questionCount").value(30))
                .andExpect(jsonPath("$.passPercent").value(70))
                .andExpect(jsonPath("$.timeLimitMinutes").value(60))
                .andExpect(jsonPath("$.attemptsLeft").value(2))
                .andExpect(jsonPath("$.bankReady").value(true))
                .andExpect(jsonPath("$.questions").doesNotExist());

        mockMvc.perform(post("/api/courses/" + course.getId() + "/exam/attempts").cookie(learnerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attemptNumber").value(1))
                .andExpect(jsonPath("$.cycleNumber").value(1))
                .andExpect(jsonPath("$.questions.length()").value(30))
                .andExpect(jsonPath("$.questions[0].options[0].correct").doesNotExist())
                .andExpect(jsonPath("$.questions[0].options[0].text").isNotEmpty());

        assertEquals(1, examRepository.count());
        assertEquals(30, examQuestionRepository.count());
        assertEquals(60, examOptionRepository.count());
        assertEquals(1, attemptRepository.count());
        assertEquals(30, attemptQuestionRepository.count());
        assertEquals(60, attemptOptionRepository.count());
    }

    @Test
    void thirtyAreDrawnFromThirtyFive_withoutDuplicates() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        grant(learner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        saveBank(course.getId(), 35, 30, true, "Bank", trainerCookie);
        approve(course);

        ExamAttempt attempt = start(course.getId(), learner, learnerCookie);
        List<ExamAttemptQuestion> snapshots = attemptQuestionRepository
                .findByAttemptIdOrderByPositionAsc(attempt.getId());
        assertEquals(30, snapshots.size());

        Set<Long> sourceIds = snapshots.stream()
                .map(ExamAttemptQuestion::getSourceQuestionId)
                .collect(Collectors.toSet());
        assertEquals(30, sourceIds.size());

        Set<Long> bankIds = examQuestionRepository
                .findByExamIdOrderByPositionAsc(examId(course.getId()))
                .stream()
                .map(ExamQuestion::getId)
                .collect(Collectors.toSet());
        assertTrue(bankIds.containsAll(sourceIds));
    }

    @Test
    void aTwentyNineQuestionBank_refusesToStart() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        grant(learner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        saveBank(course.getId(), 29, 30, false, "Bank", trainerCookie);
        approve(course);

        mockMvc.perform(post("/api/courses/" + course.getId() + "/exam/attempts").cookie(learnerCookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The exam bank needs at least 30 questions."));

        assertEquals(0, attemptRepository.count());
    }

    @Test
    void snapshotSurvivesAnExamEdit_andTheVersionMoves() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        grant(learner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        saveBank(course.getId(), 2, 2, false, "Original", trainerCookie);
        approve(course);
        ExamAttempt attempt = start(course.getId(), learner, learnerCookie);

        List<ExamAttemptQuestion> before = attemptQuestionRepository
                .findByAttemptIdOrderByPositionAsc(attempt.getId());
        String prompt = before.get(0).getPrompt();
        String optionText = attemptOptionRepository
                .findByAttemptQuestionIdOrderByPositionAsc(before.get(0).getId())
                .get(0)
                .getText();

        saveBank(course.getId(), 2, 2, false, "Edited", trainerCookie);
        approve(course);

        mockMvc.perform(post("/api/courses/" + course.getId() + "/exam/attempts").cookie(learnerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attemptId").value(attempt.getId()));

        List<ExamAttemptQuestion> after = attemptQuestionRepository
                .findByAttemptIdOrderByPositionAsc(attempt.getId());
        assertEquals(prompt, after.get(0).getPrompt());
        assertEquals(optionText, attemptOptionRepository
                .findByAttemptQuestionIdOrderByPositionAsc(after.get(0).getId())
                .get(0)
                .getText());

        Exam exam = examRepository.findByCourseId(course.getId()).orElseThrow();
        ExamAttempt reloaded = attemptRepository.findById(attempt.getId()).orElseThrow();
        assertEquals(2, exam.getVersion());
        assertEquals(1, reloaded.getExamVersion());
        assertEquals(1, attemptRepository.count());
    }

    @Test
    void seventyPercentPasses_andSixtySevenPercentFails() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User passingLearner = seedUser("passing", Role.TRAINEE);
        User failingLearner = seedUser("failing", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        grant(passingLearner, course);
        grant(failingLearner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie passingCookie = loginAndGrabCookie("passing@mail.com");
        jakarta.servlet.http.Cookie failingCookie = loginAndGrabCookie("failing@mail.com");

        saveBank(course.getId(), 30, 30, false, "Bank", trainerCookie);
        approve(course);

        ExamAttempt passingAttempt = start(course.getId(), passingLearner, passingCookie);
        submit(passingAttempt, passingCookie, 21)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correctCount").value(21))
                .andExpect(jsonPath("$.questionCount").value(30))
                .andExpect(jsonPath("$.scorePercent").value(70))
                .andExpect(jsonPath("$.passPercent").value(70))
                .andExpect(jsonPath("$.passed").value(true));

        ExamAttempt failingAttempt = start(course.getId(), failingLearner, failingCookie);
        submit(failingAttempt, failingCookie, 20)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correctCount").value(20))
                .andExpect(jsonPath("$.questionCount").value(30))
                .andExpect(jsonPath("$.scorePercent").value(67))
                .andExpect(jsonPath("$.passed").value(false));
    }

    @Test
    void passingEndsTheExam_butAFailedAttemptDoesNot() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User passingLearner = seedUser("passing", Role.TRAINEE);
        User failingLearner = seedUser("failing", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        grant(passingLearner, course);
        grant(failingLearner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie passingCookie = loginAndGrabCookie("passing@mail.com");
        jakarta.servlet.http.Cookie failingCookie = loginAndGrabCookie("failing@mail.com");

        saveBank(course.getId(), 2, 2, false, "Bank", trainerCookie);
        approve(course);

        ExamAttempt passingAttempt = start(course.getId(), passingLearner, passingCookie);
        submit(passingAttempt, passingCookie, 2)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passed").value(true));

        mockMvc.perform(post("/api/courses/" + course.getId() + "/exam/attempts").cookie(passingCookie))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("You already passed this exam."));
        assertEquals(1, attemptRepository
                .findByExamIdAndUserIdOrderByAttemptNumberAsc(examId(course.getId()), passingLearner.getId())
                .size());

        ExamAttempt failingAttempt = start(course.getId(), failingLearner, failingCookie);
        submit(failingAttempt, failingCookie, 0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passed").value(false));

        mockMvc.perform(post("/api/courses/" + course.getId() + "/exam/attempts").cookie(failingCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attemptNumber").value(2));
        assertEquals(2, attemptRepository
                .findByExamIdAndUserIdOrderByAttemptNumberAsc(examId(course.getId()), failingLearner.getId())
                .size());
    }

    @Test
    void twoFailures_startTheSevenDayCooldown_andTheNextCycleOpensAfterIt() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        grant(learner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        saveBank(course.getId(), 2, 2, false, "Bank", trainerCookie);
        approve(course);

        ExamAttempt first = start(course.getId(), learner, learnerCookie);
        submit(first, learnerCookie, 0).andExpect(status().isOk());

        ExamAttempt second = start(course.getId(), learner, learnerCookie);
        submit(second, learnerCookie, 0).andExpect(status().isOk());

        mockMvc.perform(post("/api/courses/" + course.getId() + "/exam/attempts").cookie(learnerCookie))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("The next attempt opens on ")));

        ExamAttempt secondReloaded = attemptRepository.findById(second.getId()).orElseThrow();
        secondReloaded.setSubmittedAt(LocalDateTime.now().minusDays(8));
        attemptRepository.save(secondReloaded);

        mockMvc.perform(post("/api/courses/" + course.getId() + "/exam/attempts").cookie(learnerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attemptNumber").value(3))
                .andExpect(jsonPath("$.cycleNumber").value(2));
    }

    @Test
    void aGrantedExtraAttempt_bypassesTheCooldown_andTheBestScoreStillCounts() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        grant(learner, course);
        enrollmentRepository.save(Enrollment.builder()
                .user(learner)
                .course(course)
                .grantedAt(LocalDateTime.now())
                .build());
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        saveBank(course.getId(), 2, 2, false, "Bank", trainerCookie);
        approve(course);

        ExamAttempt first = start(course.getId(), learner, learnerCookie);
        submit(first, learnerCookie, 0).andExpect(status().isOk());
        ExamAttempt second = start(course.getId(), learner, learnerCookie);
        submit(second, learnerCookie, 0).andExpect(status().isOk());

        mockMvc.perform(post("/api/courses/" + course.getId() + "/exam/attempts").cookie(learnerCookie))
                .andExpect(status().isConflict());

        Exam exam = examRepository.findByCourseId(course.getId()).orElseThrow();
        mockMvc.perform(post("/api/trainer/assessment-grants")
                        .cookie(trainerCookie)
                        .contentType(FORM)
                        .param("learnerId", String.valueOf(learner.getId()))
                        .param("courseId", String.valueOf(course.getId()))
                        .param("kind", "EXAM_EXTRA_ATTEMPT")
                        .param("examId", String.valueOf(exam.getId()))
                        .param("reason", "Verified technical issue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("EXAM_EXTRA_ATTEMPT"));

        mockMvc.perform(post("/api/courses/" + course.getId() + "/exam/attempts").cookie(learnerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attemptNumber").value(3))
                .andExpect(jsonPath("$.cycleNumber").value(1));

        ExamAttempt third = attemptRepository
                .findByExamIdAndUserIdOrderByAttemptNumberAsc(exam.getId(), learner.getId())
                .get(2);
        submit(third, learnerCookie, 2)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passed").value(true));

        mockMvc.perform(get("/api/courses/" + course.getId() + "/results/mine")
                        .cookie(learnerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quizAveragePercent").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.finalGradePercent").value(100.0))
                .andExpect(jsonPath("$.examBestPercent").value(100.0))
                .andExpect(jsonPath("$.examPassed").value(true))
                .andExpect(jsonPath("$.examAttemptsUsed").value(3))
                .andExpect(jsonPath("$.extraAttemptGranted").value(false));

        mockMvc.perform(get("/api/notifications/unread-count").cookie(trainerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unread").value(4));
    }

    @Test
    void expiredAttempt_isGradedFromAutosavedAnswers() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        grant(learner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        saveBank(course.getId(), 2, 2, false, "Bank", trainerCookie);
        approve(course);

        ExamAttempt attempt = start(course.getId(), learner, learnerCookie);
        autosaveAllCorrect(attempt, learnerCookie);
        expire(attempt);

        mockMvc.perform(post("/api/exam-attempts/" + attempt.getId() + "/submit")
                        .cookie(learnerCookie)
                        .contentType(FORM))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EXPIRED"))
                .andExpect(jsonPath("$.late").value(true))
                .andExpect(jsonPath("$.correctCount").value(2))
                .andExpect(jsonPath("$.scorePercent").value(100))
                .andExpect(jsonPath("$.passed").value(true));

        ExamAttempt reloaded = attemptRepository.findById(attempt.getId()).orElseThrow();
        assertEquals(ExamAttemptStatus.EXPIRED, reloaded.getStatus());
        assertEquals(100, reloaded.getScorePercent());
        assertTrue(reloaded.isPassed());
    }

    @Test
    void editingABankWithAttempts_makesANewVersion_butDeletingItIsRefused() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        grant(learner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        saveBank(course.getId(), 2, 2, false, "Original", trainerCookie);
        approve(course);
        start(course.getId(), learner, learnerCookie);

        saveBank(course.getId(), 2, 2, false, "Edited", trainerCookie);
        assertEquals(2, examRepository.findByCourseId(course.getId()).orElseThrow().getVersion());

        mockMvc.perform(delete("/api/trainer/courses/" + course.getId() + "/exam").cookie(trainerCookie))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("This exam has attempts and cannot be deleted."));

        assertEquals(1, examRepository.count());
        assertEquals(1, attemptRepository.count());
    }

    @Test
    void onlyTheOwningTrainer_andLearnersWithAccess_canUseTheExam() throws Exception {
        cleanTables();
        User owner = seedUser("owner", Role.TRAINER);
        User other = seedUser("other", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(owner, CourseStatus.APPROVED);
        jakarta.servlet.http.Cookie ownerCookie = loginAndGrabCookie("owner@mail.com");
        jakarta.servlet.http.Cookie otherCookie = loginAndGrabCookie("other@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        saveBank(course.getId(), 2, 2, false, "Bank", ownerCookie);
        approve(course);

        mockMvc.perform(get("/api/trainer/courses/" + course.getId() + "/exam").cookie(otherCookie))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message")
                        .value("This course belongs to another trainer."));

        mockMvc.perform(bankSave(course.getId(), 2, 2, false, "Other").cookie(otherCookie))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/courses/" + course.getId() + "/exam").cookie(learnerCookie))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/courses/" + course.getId() + "/exam/attempts").cookie(learnerCookie))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/courses/" + course.getId() + "/exam"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(examSave(course.getId(), "2", "70", "60", "2", "7", false))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void missingExam_unapprovedCourse_andAnotherLearnersAttempt_areNotFound() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learnerA = seedUser("learner-a", Role.TRAINEE);
        User learnerB = seedUser("learner-b", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        grant(learnerA, course);
        grant(learnerB, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerACookie = loginAndGrabCookie("learner-a@mail.com");
        jakarta.servlet.http.Cookie learnerBCookie = loginAndGrabCookie("learner-b@mail.com");

        mockMvc.perform(get("/api/trainer/courses/" + course.getId() + "/exam").cookie(trainerCookie))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("This course has no final exam yet."));

        mockMvc.perform(get("/api/courses/" + course.getId() + "/exam").cookie(learnerACookie))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("This course has no final exam yet."));

        mockMvc.perform(post("/api/courses/" + course.getId() + "/exam/attempts").cookie(learnerACookie))
                .andExpect(status().isNotFound());

        saveBank(course.getId(), 2, 2, false, "Bank", trainerCookie);

        mockMvc.perform(get("/api/courses/" + course.getId() + "/exam").cookie(learnerACookie))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Course not found."));

        mockMvc.perform(post("/api/courses/" + course.getId() + "/exam/attempts").cookie(learnerACookie))
                .andExpect(status().isNotFound());

        approve(course);
        ExamAttempt attempt = start(course.getId(), learnerA, learnerACookie);

        mockMvc.perform(post("/api/exam-attempts/" + attempt.getId() + "/submit")
                        .cookie(learnerBCookie)
                        .contentType(FORM))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Exam attempt not found."));

        mockMvc.perform(post("/api/exam-attempts/" + attempt.getId() + "/autosave")
                        .cookie(learnerBCookie)
                        .contentType(FORM))
                .andExpect(status().isNotFound());
    }

    @Test
    void badExamShapes_areRejectedWithClearReasons() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");

        mockMvc.perform(examSave(course.getId(), "30", "70", "60", "2", "7", false)
                        .cookie(trainerCookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Add at least one question."));

        mockMvc.perform(examSave(course.getId(), "30", "70", "60", "2", "7", false)
                        .cookie(trainerCookie)
                        .param("questions[0].prompt", "Two right answers on a single choice?")
                        .param("questions[0].type", "SINGLE_CHOICE")
                        .param("questions[0].options[0].text", "A")
                        .param("questions[0].options[0].correct", "true")
                        .param("questions[0].options[1].text", "B")
                        .param("questions[0].options[1].correct", "true"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("A single-choice question needs exactly one correct choice."));

        mockMvc.perform(examSave(course.getId(), "30", "70", "60", "2", "7", false)
                        .cookie(trainerCookie)
                        .param("questions[0].prompt", "Only one right answer on a multiple choice?")
                        .param("questions[0].type", "MULTIPLE_CHOICE")
                        .param("questions[0].options[0].text", "A")
                        .param("questions[0].options[0].correct", "true")
                        .param("questions[0].options[1].text", "B")
                        .param("questions[0].options[1].correct", "false"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("A multiple-choice question needs at least two correct choices."));

        mockMvc.perform(examSave(course.getId(), "30", "70", "60", "2", "7", false)
                        .cookie(trainerCookie)
                        .param("questions[0].prompt", "One choice is not an exam")
                        .param("questions[0].type", "SINGLE_CHOICE")
                        .param("questions[0].options[0].text", "Only")
                        .param("questions[0].options[0].correct", "true"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Each question needs at least two choices."));

        mockMvc.perform(withValidQuestion(examSave(course.getId(), "30", "0", "60", "2", "7", false))
                        .cookie(trainerCookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The pass mark must be between 1 and 100."));

        mockMvc.perform(withValidQuestion(examSave(course.getId(), "0", "70", "60", "2", "7", false))
                        .cookie(trainerCookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The exam must draw between 1 and 200 questions."));

        mockMvc.perform(withValidQuestion(examSave(course.getId(), "30", "70", "0", "2", "7", false))
                        .cookie(trainerCookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The time limit must be between 1 and 600 minutes."));

        mockMvc.perform(withValidQuestion(examSave(course.getId(), "30", "70", "60", "0", "7", false))
                        .cookie(trainerCookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The exam must allow between 1 and 10 attempts."));

        mockMvc.perform(withValidQuestion(examSave(course.getId(), "30", "70", "60", "2", "-1", false))
                        .cookie(trainerCookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The cool-down must be between 0 and 365 days."));

        mockMvc.perform(examSave(course.getId(), "30", "70", "60", "2", "7", false)
                        .cookie(trainerCookie)
                        .param("questions[0].prompt", "An essay is not an exam choice")
                        .param("questions[0].type", "ESSAY")
                        .param("questions[0].options[0].text", "A")
                        .param("questions[0].options[0].correct", "true")
                        .param("questions[0].options[1].text", "B")
                        .param("questions[0].options[1].correct", "false"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Question type must be SINGLE_CHOICE or MULTIPLE_CHOICE."));

        assertEquals(0, examRepository.count());
    }

    @Test
    void deletingAnUnusedBank_reopensTheCourse() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");

        saveBank(course.getId(), 2, 2, false, "Bank", trainerCookie);
        approve(course);

        mockMvc.perform(delete("/api/trainer/courses/" + course.getId() + "/exam").cookie(trainerCookie))
                .andExpect(status().isNoContent());

        assertEquals(0, examRepository.count());
        assertEquals(CourseStatus.PENDING,
                courseRepository.findById(course.getId()).orElseThrow().getStatus());
    }

    @Test
    void deletingACourseClearsItsExamAndAttempts() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        grant(learner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        saveBank(course.getId(), 2, 2, false, "Bank", trainerCookie);
        approve(course);
        start(course.getId(), learner, learnerCookie);

        codeRepository.deleteAll();

        mockMvc.perform(delete("/api/courses/" + course.getId()).cookie(trainerCookie))
                .andExpect(status().isNoContent());

        assertEquals(0, examRepository.count());
        assertEquals(0, attemptRepository.count());
        assertFalse(courseRepository.existsById(course.getId()));
    }

    private MockHttpServletRequestBuilder withValidQuestion(MockHttpServletRequestBuilder builder) {
        return builder
                .param("questions[0].prompt", "Question")
                .param("questions[0].type", "SINGLE_CHOICE")
                .param("questions[0].options[0].text", "A")
                .param("questions[0].options[0].correct", "true")
                .param("questions[0].options[1].text", "B")
                .param("questions[0].options[1].correct", "false");
    }
}
