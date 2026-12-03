package com.example.sitp.quiz;

import com.example.sitp.access.model.RedeemableCode;
import com.example.sitp.access.model.RedeemableCodeStatus;
import com.example.sitp.access.repository.RedeemableCodeRepository;
import com.example.sitp.access.repository.SessionRepository;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
class QuizMockMvcTest {

    private static final String FORM = "application/x-www-form-urlencoded";

    @Autowired
    private MockMvc mockMvc;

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
    private PasswordEncoder passwordEncoder;

    private void cleanTables() {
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
                .reviewNote(status == CourseStatus.REJECTED ? "Add a quiz." : null)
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

    private MockHttpServletRequestBuilder twoQuestionSave(Long chapterId) {
        return put("/api/trainer/chapters/" + chapterId + "/quiz")
                .contentType(FORM)
                .param("title", "Freight check")
                .param("questions[0].prompt", "What moves the freight?")
                .param("questions[0].type", "SINGLE_CHOICE")
                .param("questions[0].options[0].text", "A truck")
                .param("questions[0].options[0].correct", "true")
                .param("questions[0].options[1].text", "A cloud")
                .param("questions[0].options[1].correct", "false")
                .param("questions[1].prompt", "Pick the paperwork")
                .param("questions[1].type", "MULTIPLE_CHOICE")
                .param("questions[1].options[0].text", "Invoice")
                .param("questions[1].options[0].correct", "true")
                .param("questions[1].options[1].text", "Packing list")
                .param("questions[1].options[1].correct", "true")
                .param("questions[1].options[2].text", "A song")
                .param("questions[1].options[2].correct", "false");
    }

    private Long correctOptionId(Long questionId) {
        return optionRepository.findByQuestionIdOrderByPositionAsc(questionId).stream()
                .filter(QuizOption::isCorrect)
                .map(QuizOption::getId)
                .findFirst()
                .orElseThrow();
    }

    @Test
    void trainerSavesAQuiz_andTheLearnerReceivesItWithoutTheAnswers() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        grant(learner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(twoQuestionSave(chapter.getId()).cookie(trainerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chapterId").value(chapter.getId()))
                .andExpect(jsonPath("$.passPercent").value(70))
                .andExpect(jsonPath("$.questions.length()").value(2))
                .andExpect(jsonPath("$.questions[0].options[0].correct").value(true))
                .andExpect(jsonPath("$.questions[0].options[1].correct").value(false))
                .andExpect(jsonPath("$.attemptCount").value(0));

        approve(course);

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/quiz").cookie(learnerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Freight check"))
                .andExpect(jsonPath("$.questions.length()").value(2))
                .andExpect(jsonPath("$.questions[0].type").value("SINGLE_CHOICE"))
                .andExpect(jsonPath("$.questions[0].options[0].correct", nullValue()))
                .andExpect(jsonPath("$.attemptCount", nullValue()));

        assertEquals(1, quizRepository.count());
    }

    @Test
    void submittingCorrectAnswers_passes_andTheAttemptsAreRecorded() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        grant(learner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(twoQuestionSave(chapter.getId()).cookie(trainerCookie))
                .andExpect(status().isOk());

        approve(course);

        List<QuizQuestion> questions = questionRepository.findAll().stream()
                .sorted((a, b) -> a.getPosition() - b.getPosition())
                .toList();
        Long singleCorrect = correctOptionId(questions.get(0).getId());
        List<Long> multiCorrect = optionRepository
                .findByQuestionIdOrderByPositionAsc(questions.get(1).getId()).stream()
                .filter(QuizOption::isCorrect)
                .map(QuizOption::getId)
                .toList();

        mockMvc.perform(post("/api/chapters/" + chapter.getId() + "/quiz/submit")
                        .cookie(learnerCookie)
                        .contentType(FORM)
                        .param("answers[0].questionId", String.valueOf(questions.get(0).getId()))
                        .param("answers[0].optionIds[0]", String.valueOf(singleCorrect))
                        .param("answers[1].questionId", String.valueOf(questions.get(1).getId()))
                        .param("answers[1].optionIds[0]", String.valueOf(multiCorrect.get(0)))
                        .param("answers[1].optionIds[1]", String.valueOf(multiCorrect.get(1))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scorePercent").value(100))
                .andExpect(jsonPath("$.correctCount").value(2))
                .andExpect(jsonPath("$.questionCount").value(2))
                .andExpect(jsonPath("$.passed").value(true))
                .andExpect(jsonPath("$.questions[0].correct").value(true))
                .andExpect(jsonPath("$.questions[1].correctOptionIds.length()").value(2));

        List<QuizOption> secondOptions =
                optionRepository.findByQuestionIdOrderByPositionAsc(questions.get(1).getId());
        mockMvc.perform(post("/api/chapters/" + chapter.getId() + "/quiz/submit")
                        .cookie(learnerCookie)
                        .contentType(FORM)
                        .param("answers[0].questionId", String.valueOf(questions.get(0).getId()))
                        .param("answers[0].optionIds[0]", String.valueOf(singleCorrect))
                        .param("answers[1].questionId", String.valueOf(questions.get(1).getId()))
                        .param("answers[1].optionIds[0]",
                                String.valueOf(secondOptions.get(secondOptions.size() - 1).getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scorePercent").value(50))
                .andExpect(jsonPath("$.correctCount").value(1))
                .andExpect(jsonPath("$.passed").value(false));

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/quiz/attempts/mine")
                        .cookie(learnerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].scorePercent").value(50))
                .andExpect(jsonPath("$[1].scorePercent").value(100));

        mockMvc.perform(get("/api/trainer/chapters/" + chapter.getId() + "/quiz")
                        .cookie(trainerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attemptCount").value(2))
                .andExpect(jsonPath("$.passCount").value(1));

        assertEquals(2, attemptRepository.count());
        assertEquals(4, answerRepository.count());
    }

    @Test
    void aCustomPassMark_isHonoured() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        grant(learner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(twoQuestionSave(chapter.getId())
                        .cookie(trainerCookie)
                        .param("passPercent", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passPercent").value(50));

        approve(course);

        List<QuizQuestion> questions = questionRepository.findAll().stream()
                .sorted((a, b) -> a.getPosition() - b.getPosition())
                .toList();

        mockMvc.perform(post("/api/chapters/" + chapter.getId() + "/quiz/submit")
                        .cookie(learnerCookie)
                        .contentType(FORM)
                        .param("answers[0].questionId", String.valueOf(questions.get(0).getId()))
                        .param("answers[0].optionIds[0]",
                                String.valueOf(correctOptionId(questions.get(0).getId()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scorePercent").value(50))
                .andExpect(jsonPath("$.passPercent").value(50))
                .andExpect(jsonPath("$.passed").value(true));
    }

    @Test
    void badQuizShapes_areRejectedWithClearReasons() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");

        mockMvc.perform(put("/api/trainer/chapters/" + chapter.getId() + "/quiz")
                        .cookie(trainerCookie)
                        .contentType(FORM)
                        .param("passPercent", "70"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Add at least one question."));

        mockMvc.perform(put("/api/trainer/chapters/" + chapter.getId() + "/quiz")
                        .cookie(trainerCookie)
                        .contentType(FORM)
                        .param("questions[0].prompt", "Two right answers on a single choice?")
                        .param("questions[0].type", "SINGLE_CHOICE")
                        .param("questions[0].options[0].text", "A")
                        .param("questions[0].options[0].correct", "true")
                        .param("questions[0].options[1].text", "B")
                        .param("questions[0].options[1].correct", "true"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("A single-choice question needs exactly one correct choice."));

        mockMvc.perform(put("/api/trainer/chapters/" + chapter.getId() + "/quiz")
                        .cookie(trainerCookie)
                        .contentType(FORM)
                        .param("questions[0].prompt", "Only one right answer on a multiple choice?")
                        .param("questions[0].type", "MULTIPLE_CHOICE")
                        .param("questions[0].options[0].text", "A")
                        .param("questions[0].options[0].correct", "true")
                        .param("questions[0].options[1].text", "B")
                        .param("questions[0].options[1].correct", "false"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("A multiple-choice question needs at least two correct choices."));

        mockMvc.perform(put("/api/trainer/chapters/" + chapter.getId() + "/quiz")
                        .cookie(trainerCookie)
                        .contentType(FORM)
                        .param("questions[0].prompt", "One choice is not a quiz")
                        .param("questions[0].type", "SINGLE_CHOICE")
                        .param("questions[0].options[0].text", "Only")
                        .param("questions[0].options[0].correct", "true"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Each question needs at least two choices."));

        mockMvc.perform(twoQuestionSave(chapter.getId())
                        .cookie(trainerCookie)
                        .param("passPercent", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The pass mark must be between 1 and 100."));

        mockMvc.perform(put("/api/trainer/chapters/" + chapter.getId() + "/quiz")
                        .cookie(trainerCookie)
                        .contentType(FORM)
                        .param("questions[0].prompt", "An essay is not a quiz choice")
                        .param("questions[0].type", "ESSAY")
                        .param("questions[0].options[0].text", "A")
                        .param("questions[0].options[0].correct", "true")
                        .param("questions[0].options[1].text", "B")
                        .param("questions[0].options[1].correct", "false"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Question type must be SINGLE_CHOICE or MULTIPLE_CHOICE."));

        assertEquals(0, quizRepository.count());
    }

    @Test
    void aQuizIsOneRowPerChapter_andSavingAgainReplacesTheQuestions() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");

        mockMvc.perform(put("/api/trainer/chapters/" + chapter.getId() + "/quiz")
                        .cookie(trainerCookie)
                        .contentType(FORM)
                        .param("questions[0].prompt", "First version")
                        .param("questions[0].type", "SINGLE_CHOICE")
                        .param("questions[0].options[0].text", "A")
                        .param("questions[0].options[0].correct", "true")
                        .param("questions[0].options[1].text", "B")
                        .param("questions[0].options[1].correct", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions.length()").value(1));

        mockMvc.perform(twoQuestionSave(chapter.getId()).cookie(trainerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions.length()").value(2));

        assertEquals(1, quizRepository.count());
        assertEquals(2, questionRepository.count());
        assertEquals(5, optionRepository.count());
    }

    @Test
    void savingAQuiz_reopensAnApprovedCourseForReview() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");

        mockMvc.perform(twoQuestionSave(chapter.getId()).cookie(trainerCookie))
                .andExpect(status().isOk());

        Course reloaded = courseRepository.findById(course.getId()).orElseThrow();
        assertEquals(CourseStatus.PENDING, reloaded.getStatus());
        assertNull(reloaded.getReviewNote());
    }

    @Test
    void onlyTheOwningTrainer_canReadOrSaveTheQuiz() throws Exception {
        cleanTables();
        User owner = seedUser("owner", Role.TRAINER);
        seedUser("other", Role.TRAINER);
        seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(owner, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        jakarta.servlet.http.Cookie ownerCookie = loginAndGrabCookie("owner@mail.com");
        jakarta.servlet.http.Cookie otherCookie = loginAndGrabCookie("other@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(twoQuestionSave(chapter.getId()).cookie(ownerCookie))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/trainer/chapters/" + chapter.getId() + "/quiz")
                        .cookie(otherCookie))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message")
                        .value("This course belongs to another trainer."));

        mockMvc.perform(get("/api/trainer/chapters/" + chapter.getId() + "/quiz")
                        .cookie(learnerCookie))
                .andExpect(status().isForbidden());

        mockMvc.perform(twoQuestionSave(chapter.getId()).cookie(otherCookie))
                .andExpect(status().isForbidden());
    }

    @Test
    void learnersWithoutAccess_areForbidden_andAnonymousIsUnauthorized() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(twoQuestionSave(chapter.getId()).cookie(trainerCookie))
                .andExpect(status().isOk());

        approve(course);

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/quiz").cookie(learnerCookie))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/chapters/" + chapter.getId() + "/quiz/submit")
                        .cookie(learnerCookie)
                        .contentType(FORM))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/quiz"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(put("/api/trainer/chapters/" + chapter.getId() + "/quiz")
                        .contentType(FORM)
                        .param("questions[0].prompt", "Anonymous?"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void aMissingQuiz_isNotFound_everywhere() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        grant(learner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(get("/api/trainer/chapters/" + chapter.getId() + "/quiz")
                        .cookie(trainerCookie))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("This episode has no quiz yet."));

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/quiz").cookie(learnerCookie))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/chapters/" + chapter.getId() + "/quiz/submit")
                        .cookie(learnerCookie)
                        .contentType(FORM))
                .andExpect(status().isNotFound());
    }

    @Test
    void anUnapprovedCourse_hidesTheQuizFromLearners_butNotFromItsOwner() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        grant(learner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(twoQuestionSave(chapter.getId()).cookie(trainerCookie))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/trainer/chapters/" + chapter.getId() + "/quiz")
                        .cookie(trainerCookie))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/quiz").cookie(learnerCookie))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Course not found."));
    }

    @Test
    void deletingTheQuiz_answersNoContent_andCascadesItsAttempts() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        grant(learner, course);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(twoQuestionSave(chapter.getId()).cookie(trainerCookie))
                .andExpect(status().isOk());
        approve(course);
        mockMvc.perform(post("/api/chapters/" + chapter.getId() + "/quiz/submit")
                        .cookie(learnerCookie)
                        .contentType(FORM))
                .andExpect(status().isOk());

        assertTrue(attemptRepository.count() > 0);

        mockMvc.perform(delete("/api/trainer/chapters/" + chapter.getId() + "/quiz")
                        .cookie(trainerCookie))
                .andExpect(status().isNoContent());

        assertEquals(0, quizRepository.count());
        assertEquals(0, attemptRepository.count());
        assertEquals(0, answerRepository.count());

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/quiz").cookie(learnerCookie))
                .andExpect(status().isNotFound());
    }

    @Test
    void deletingTheChapter_cascadesTheQuiz() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");

        mockMvc.perform(twoQuestionSave(chapter.getId()).cookie(trainerCookie))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/chapters/" + chapter.getId()).cookie(trainerCookie))
                .andExpect(status().isNoContent());

        assertEquals(0, quizRepository.count());
        assertEquals(0, questionRepository.count());
        assertEquals(0, optionRepository.count());
        assertFalse(chapterRepository.existsById(chapter.getId()));
    }

    @Test
    void theQuizEndpoint_isPubliclyReadableOnlyThroughTheGuards() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        Course course = seedCourse(trainer, CourseStatus.APPROVED);
        Chapter chapter = seedChapter(course, "First step", 1);
        jakarta.servlet.http.Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");

        mockMvc.perform(twoQuestionSave(chapter.getId()).cookie(trainerCookie))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/quiz"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/chapters/999999/quiz").cookie(trainerCookie))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Episode not found."));
    }
}
