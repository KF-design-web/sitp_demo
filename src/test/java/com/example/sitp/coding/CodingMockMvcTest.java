package com.example.sitp.coding;

import com.example.sitp.access.model.RedeemableCode;
import com.example.sitp.access.model.RedeemableCodeStatus;
import com.example.sitp.access.repository.RedeemableCodeRepository;
import com.example.sitp.access.repository.SessionRepository;
import com.example.sitp.activity.model.ActivityAction;
import com.example.sitp.activity.repository.ActivityLogRepository;
import com.example.sitp.certificate.repository.CertificateRepository;
import com.example.sitp.coding.repository.CodingDraftRepository;
import com.example.sitp.coding.repository.CodingExerciseRepository;
import com.example.sitp.course.model.Audience;
import com.example.sitp.course.model.Chapter;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.ChapterNoteRepository;
import com.example.sitp.course.repository.ChapterRepository;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.course.repository.CourseReviewLogRepository;
import com.example.sitp.payment.repository.PaymentProofRepository;
import com.example.sitp.quiz.model.Quiz;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
class CodingMockMvcTest {

    private static final String FORM = "application/x-www-form-urlencoded";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CodingExerciseRepository exerciseRepository;

    @Autowired
    private CodingDraftRepository draftRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private QuizQuestionRepository questionRepository;

    @Autowired
    private QuizOptionRepository optionRepository;

    @Autowired
    private QuizAttemptRepository attemptRepository;

    @Autowired
    private QuizAnswerRepository answerRepository;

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
    private CertificateRepository certificateRepository;

    @Autowired
    private ActivityLogRepository activityLogRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private void cleanTables() {
        draftRepository.deleteAll();
        exerciseRepository.deleteAll();
        answerRepository.deleteAll();
        attemptRepository.deleteAll();
        optionRepository.deleteAll();
        questionRepository.deleteAll();
        quizRepository.deleteAll();
        noteRepository.deleteAll();
        reviewLogRepository.deleteAll();
        paymentProofRepository.deleteAll();
        codeRepository.deleteAll();
        sessionRepository.deleteAll();
        certificateRepository.deleteAll();
        activityLogRepository.deleteAll();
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
                .build());
    }

    private Chapter seedChapter(Course course, String title, int position) {
        return chapterRepository.save(Chapter.builder()
                .title(title)
                .position(position)
                .course(course)
                .build());
    }

    private Quiz seedQuiz(Chapter chapter) {
        LocalDateTime now = LocalDateTime.now();
        return quizRepository.save(Quiz.builder()
                .chapter(chapter)
                .title("Freight check")
                .passPercent(70)
                .createdAt(now)
                .updatedAt(now)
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

    private MockHttpServletRequestBuilder lessonTool(Long chapterId,
                                                     String language,
                                                     String code) {
        return put("/api/trainer/chapters/" + chapterId + "/coding-exercise")
                .contentType(FORM)
                .param("title", "Practice")
                .param("prompt", "Write a small program.")
                .param("language", language)
                .param("starterCode", code)
                .param("solutionCode", code);
    }

    private MockHttpServletRequestBuilder quizTool(Long chapterId,
                                                   String language,
                                                   String code,
                                                   String expected) {
        return put("/api/trainer/chapters/" + chapterId + "/quiz/coding-exercise")
                .contentType(FORM)
                .param("title", "Quiz practice")
                .param("prompt", "Print the greeting.")
                .param("language", language)
                .param("starterCode", code)
                .param("expectedOutput", expected)
                .param("solutionCode", code);
    }

    @Test
    void trainerSavesAnEpisodeTool_andTheLearnerReadsItWithoutTheSolution() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        grant(learner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(lessonTool(chapter.getId(), "JAVASCRIPT", "console.log('hi');")
                        .cookie(trainerCookie)
                        .param("expectedOutput", "hi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetType").value("CHAPTER"))
                .andExpect(jsonPath("$.chapterId").value(chapter.getId()))
                .andExpect(jsonPath("$.quizId", nullValue()))
                .andExpect(jsonPath("$.language").value("JAVASCRIPT"))
                .andExpect(jsonPath("$.solutionCode").value("console.log('hi');"));

        approve(course);

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/coding-exercise")
                        .cookie(learnerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Practice"))
                .andExpect(jsonPath("$.starterCode").value("console.log('hi');"))
                .andExpect(jsonPath("$.expectedOutput").value("hi"))
                .andExpect(jsonPath("$.solutionCode", nullValue()));

        assertEquals(1, exerciseRepository.count());
    }

    @Test
    void trainerSavesAQuizTool_andTheLearnerReadsItWithoutTheSolution() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        Quiz quiz = seedQuiz(chapter);
        grant(learner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(quizTool(chapter.getId(), "PYTHON",
                        "print('hello')", "hello")
                        .cookie(trainerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetType").value("QUIZ"))
                .andExpect(jsonPath("$.chapterId").value(chapter.getId()))
                .andExpect(jsonPath("$.quizId").value(quiz.getId()))
                .andExpect(jsonPath("$.expectedOutput").value("hello"))
                .andExpect(jsonPath("$.solutionCode").value("print('hello')"));

        approve(course);

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/quiz/coding-exercise")
                        .cookie(learnerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetType").value("QUIZ"))
                .andExpect(jsonPath("$.language").value("PYTHON"))
                .andExpect(jsonPath("$.solutionCode", nullValue()));
    }

    @Test
    void badToolShapes_areRejectedWithClearReasons() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");

        mockMvc.perform(put("/api/trainer/chapters/" + chapter.getId() + "/coding-exercise")
                        .cookie(trainerCookie)
                        .contentType(FORM)
                        .param("prompt", " ")
                        .param("language", "JAVASCRIPT")
                        .param("starterCode", "console.log('hi');"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Add the coding tool prompt."));

        mockMvc.perform(put("/api/trainer/chapters/" + chapter.getId() + "/coding-exercise")
                        .cookie(trainerCookie)
                        .contentType(FORM)
                        .param("prompt", "Write code.")
                        .param("language", "JAVASCRIPT")
                        .param("starterCode", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Add the starter code."));

        mockMvc.perform(lessonTool(chapter.getId(), "RUBY", "puts 'hi'")
                        .cookie(trainerCookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("The language must be HTML_CSS, JAVASCRIPT, PYTHON or JAVA."));

        mockMvc.perform(lessonTool(chapter.getId(), "PYTHON", "print('hi')")
                        .cookie(trainerCookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Python and Java tools need the expected output."));

        mockMvc.perform(lessonTool(chapter.getId(), "JAVA", "System.out.println(\"hi\");")
                        .cookie(trainerCookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Python and Java tools need the expected output."));

        assertEquals(0, exerciseRepository.count());
    }

    @Test
    void onlyTheOwningTrainer_canManageTheTool() throws Exception {
        cleanTables();
        User owner = seedUser("owner", Role.TRAINER);
        seedUser("other", Role.TRAINER);
        seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(owner, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        jakarta.servlet.http.Cookie ownerCookie = loginAndGrabCookie("owner@mail.com");
        jakarta.servlet.http.Cookie otherCookie = loginAndGrabCookie("other@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(lessonTool(chapter.getId(), "JAVASCRIPT", "console.log('hi');")
                        .cookie(ownerCookie)
                        .param("expectedOutput", "hi"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/trainer/chapters/" + chapter.getId() + "/coding-exercise")
                        .cookie(otherCookie))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("This course belongs to another trainer."));

        mockMvc.perform(lessonTool(chapter.getId(), "JAVASCRIPT", "console.log('other');")
                        .cookie(otherCookie)
                        .param("expectedOutput", "other"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/trainer/chapters/" + chapter.getId() + "/coding-exercise")
                        .cookie(learnerCookie))
                .andExpect(status().isForbidden());
    }

    @Test
    void learnersReadOnlyAfterApproval_andWithCourseAccess() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        grant(learner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(lessonTool(chapter.getId(), "JAVASCRIPT", "console.log('hi');")
                        .cookie(trainerCookie)
                        .param("expectedOutput", "hi"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/coding-exercise")
                        .cookie(learnerCookie))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Course not found."));

        approve(course);
        User stranger = seedUser("stranger", Role.TRAINEE);
        jakarta.servlet.http.Cookie strangerCookie = loginAndGrabCookie("stranger@mail.com");
        assertNotNull(stranger);

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/coding-exercise")
                        .cookie(strangerCookie))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/coding-exercise"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/coding-exercise")
                        .cookie(learnerCookie))
                .andExpect(status().isOk());
    }

    @Test
    void aMissingTool_isNotFoundEverywhere() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        grant(learner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(get("/api/trainer/chapters/" + chapter.getId() + "/coding-exercise")
                        .cookie(trainerCookie))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Coding tool not found."));

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/coding-exercise")
                        .cookie(learnerCookie))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Coding tool not found."));

        mockMvc.perform(get("/api/trainer/chapters/" + chapter.getId() + "/quiz/coding-exercise")
                        .cookie(trainerCookie))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("This episode has no quiz yet."));

        seedQuiz(chapter);
        mockMvc.perform(get("/api/trainer/chapters/" + chapter.getId() + "/quiz/coding-exercise")
                        .cookie(trainerCookie))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Coding tool not found."));

        mockMvc.perform(get("/api/coding-exercises/999999/draft").cookie(learnerCookie))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Coding tool not found."));
    }

    @Test
    void aDraftIsSavedPerLearner_andAnotherLearnerCannotSeeIt() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User first = seedUser("first", Role.TRAINEE);
        User second = seedUser("second", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        grant(first, course);
        grant(second, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie firstCookie = loginAndGrabCookie("first@mail.com");
        jakarta.servlet.http.Cookie secondCookie = loginAndGrabCookie("second@mail.com");

        mockMvc.perform(lessonTool(chapter.getId(), "JAVASCRIPT", "console.log('hi');")
                        .cookie(trainerCookie)
                        .param("expectedOutput", "hi"))
                .andExpect(status().isOk());
        approve(course);

        Long exerciseId = exerciseRepository.findByChapterId(chapter.getId()).orElseThrow().getId();

        mockMvc.perform(get("/api/coding-exercises/" + exerciseId + "/draft")
                        .cookie(firstCookie))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No saved code yet."));

        mockMvc.perform(put("/api/coding-exercises/" + exerciseId + "/draft")
                        .cookie(firstCookie)
                        .contentType(FORM)
                        .param("code", "first learner code")
                        .param("completed", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("first learner code"))
                .andExpect(jsonPath("$.completed").value(true))
                .andExpect(jsonPath("$.completedAt").isNotEmpty())
                .andExpect(jsonPath("$.lastSavedAt").isNotEmpty());

        mockMvc.perform(get("/api/coding-exercises/" + exerciseId + "/draft")
                        .cookie(firstCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("first learner code"))
                .andExpect(jsonPath("$.completed").value(true));

        mockMvc.perform(get("/api/coding-exercises/" + exerciseId + "/draft")
                        .cookie(secondCookie))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No saved code yet."));

        mockMvc.perform(put("/api/coding-exercises/" + exerciseId + "/draft")
                        .cookie(secondCookie)
                        .contentType(FORM)
                        .param("code", "second learner code")
                        .param("completed", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(false));

        mockMvc.perform(get("/api/coding-exercises/" + exerciseId + "/draft")
                        .cookie(firstCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("first learner code"));

        assertEquals(2, draftRepository.count());
        assertEquals(0, attemptRepository.count());
        assertEquals(0, certificateRepository.count());
    }

    @Test
    void oneToolPerTarget_andSavingAgainUpdatesIt() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        seedQuiz(chapter);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");

        mockMvc.perform(lessonTool(chapter.getId(), "JAVASCRIPT", "console.log('first');")
                        .cookie(trainerCookie)
                        .param("expectedOutput", "first"))
                .andExpect(status().isOk());
        mockMvc.perform(lessonTool(chapter.getId(), "JAVASCRIPT", "console.log('second');")
                        .cookie(trainerCookie)
                        .param("expectedOutput", "second"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.starterCode").value("console.log('second');"));

        mockMvc.perform(quizTool(chapter.getId(), "PYTHON", "print('hello')", "hello")
                        .cookie(trainerCookie))
                .andExpect(status().isOk());

        assertEquals(2, exerciseRepository.count());
        assertNotNull(exerciseRepository.findByChapterId(chapter.getId()).orElseThrow().getChapter());
        assertNull(exerciseRepository.findByChapterId(chapter.getId()).orElseThrow().getQuiz());
        assertNotNull(exerciseRepository.findByQuizId(quizRepository.findAll().get(0).getId())
                .orElseThrow().getQuiz());
    }

    @Test
    void savingAndDeletingATool_reopensTheCourse_andWritesActivity() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");

        mockMvc.perform(lessonTool(chapter.getId(), "JAVASCRIPT", "console.log('hi');")
                        .cookie(trainerCookie)
                        .param("expectedOutput", "hi"))
                .andExpect(status().isOk());

        assertEquals(CourseStatus.PENDING, courseRepository.findById(course.getId()).orElseThrow().getStatus());
        assertTrue(activityLogRepository.findAll().stream()
                .anyMatch(row -> row.getAction().equals(ActivityAction.CODING_EXERCISE_UPDATED.name())));

        mockMvc.perform(delete("/api/trainer/chapters/" + chapter.getId() + "/coding-exercise")
                        .cookie(trainerCookie))
                .andExpect(status().isNoContent());

        assertEquals(0, exerciseRepository.count());
        assertTrue(activityLogRepository.findAll().stream()
                .anyMatch(row -> row.getAction().equals(ActivityAction.CODING_EXERCISE_DELETED.name())));
    }

    @Test
    void deletingAChapter_cascadesTheToolAndItsDrafts() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        grant(learner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(lessonTool(chapter.getId(), "JAVASCRIPT", "console.log('hi');")
                        .cookie(trainerCookie)
                        .param("expectedOutput", "hi"))
                .andExpect(status().isOk());
        approve(course);
        Long exerciseId = exerciseRepository.findByChapterId(chapter.getId()).orElseThrow().getId();
        mockMvc.perform(put("/api/coding-exercises/" + exerciseId + "/draft")
                        .cookie(learnerCookie)
                        .contentType(FORM)
                        .param("code", "learner code"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/chapters/" + chapter.getId()).cookie(trainerCookie))
                .andExpect(status().isNoContent());

        assertEquals(0, exerciseRepository.count());
        assertEquals(0, draftRepository.count());
    }

    @Test
    void deletingAQuiz_cascadesTheQuizToolAndItsDrafts() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        seedQuiz(chapter);
        grant(learner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(quizTool(chapter.getId(), "PYTHON", "print('hello')", "hello")
                        .cookie(trainerCookie))
                .andExpect(status().isOk());
        approve(course);
        Long exerciseId = exerciseRepository.findAll().get(0).getId();
        mockMvc.perform(put("/api/coding-exercises/" + exerciseId + "/draft")
                        .cookie(learnerCookie)
                        .contentType(FORM)
                        .param("code", "learner code"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/trainer/chapters/" + chapter.getId() + "/quiz")
                        .cookie(trainerCookie))
                .andExpect(status().isNoContent());

        assertEquals(0, quizRepository.count());
        assertEquals(0, exerciseRepository.count());
        assertEquals(0, draftRepository.count());
    }
}
