package com.example.sitp.certificate;

import com.example.sitp.access.model.RedeemableCode;
import com.example.sitp.access.model.RedeemableCodeStatus;
import com.example.sitp.access.repository.RedeemableCodeRepository;
import com.example.sitp.assessment.repository.AssessmentGrantRepository;
import com.example.sitp.access.repository.SessionRepository;
import com.example.sitp.certificate.repository.CertificateCounterRepository;
import com.example.sitp.certificate.repository.CertificateRepository;
import com.example.sitp.notification.repository.NotificationRepository;
import com.example.sitp.certificate.repository.CertificateSettingsRepository;
import com.example.sitp.course.model.Audience;
import com.example.sitp.course.model.Chapter;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.ChapterNoteRepository;
import com.example.sitp.course.repository.ChapterRepository;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.course.repository.CourseReviewLogRepository;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Year;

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
class CertificateMockMvcTest {

    private static final String FORM = "application/x-www-form-urlencoded";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CertificateRepository certificateRepository;

    @Autowired
    private AssessmentGrantRepository grantRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private CertificateSettingsRepository settingsRepository;

    @Autowired
    private CertificateCounterRepository counterRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private ChapterProgressRepository progressRepository;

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
        counterRepository.deleteAll();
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

    private User seedUser(String username, Role role, AccountType type) {
        return userRepository.save(User.builder()
                .email(username + "@mail.com")
                .username(username)
                .passwordHash(passwordEncoder.encode("password123"))
                .role(role)
                .accountType(type)
                .firstName("Test")
                .lastName("Learner")
                .enabled(true)
                .build());
    }

    private Course seedCourse(User trainer, String title) {
        return courseRepository.save(Course.builder()
                .title(title)
                .targetAudience(Audience.INTERN)
                .price(new BigDecimal("49.90"))
                .trainer(trainer)
                .status(CourseStatus.APPROVED)
                .build());
    }

    private void enroll(User learner, Course course) {
        enrollmentRepository.save(Enrollment.builder()
                .user(learner)
                .course(course)
                .grantedAt(LocalDateTime.now())
                .build());
    }

    private Quiz seedQuiz(Chapter chapter) {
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

    private QuizQuestion firstQuestion(Quiz quiz) {
        return questionRepository.findByQuizIdOrderByPositionAsc(quiz.getId()).get(0);
    }

    private QuizOption correctOption(Quiz quiz) {
        return optionRepository.findByQuestionIdOrderByPositionAsc(firstQuestion(quiz).getId())
                .stream()
                .filter(QuizOption::isCorrect)
                .findFirst()
                .orElseThrow();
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

    private void saveSettings(jakarta.servlet.http.Cookie boss, String signatory) throws Exception {
        mockMvc.perform(put("/api/admin/certificate-settings")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("institutionLine", "Servoo Infinity Training Platform")
                        .param("certificateTitle", "Certificate of Completion")
                        .param("signatoryName", signatory)
                        .param("signatoryTitle", "Director of Training")
                        .param("footerNote", "Issued by SITP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ready").value(true));
    }

    @Test
    void settings_defaultUntilSaved_andOnlyTheBossWritesThem() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS, AccountType.OUTSIDER);
        seedUser("assistant", Role.ADMIN_ASSISTANT, AccountType.OUTSIDER);
        jakarta.servlet.http.Cookie boss = login("boss@mail.com");
        jakarta.servlet.http.Cookie assistant = login("assistant@mail.com");

        mockMvc.perform(get("/api/admin/certificate-settings").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.institutionLine").value("Servoo Infinity Training Platform"))
                .andExpect(jsonPath("$.certificateTitle").value("Certificate of Completion"))
                .andExpect(jsonPath("$.ready").value(false));

        mockMvc.perform(put("/api/admin/certificate-settings")
                        .cookie(assistant)
                        .contentType(FORM)
                        .param("institutionLine", "Servoo Infinity Training Platform")
                        .param("certificateTitle", "Certificate of Completion")
                        .param("signatoryName", "Assistant")
                        .param("signatoryTitle", "Director"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/admin/certificate-settings")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("institutionLine", "Servoo Infinity Training Platform")
                        .param("certificateTitle", "Certificate of Completion")
                        .param("signatoryName", "  "))
                .andExpect(status().isBadRequest());
    }

    @Test
    void issuing_requiresSavedSettings_andAnEnrollment() throws Exception {
        cleanTables();
        User bossUser = seedUser("boss", Role.BOSS, AccountType.OUTSIDER);
        bossUser.setFirstName("Boss");
        bossUser.setLastName("Demo");
        userRepository.save(bossUser);
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        User learner = seedUser("learner", Role.TRAINEE, AccountType.INTERN);
        Course course = seedCourse(trainer, "Freight Basics");
        jakarta.servlet.http.Cookie boss = login("boss@mail.com");

        mockMvc.perform(post("/api/admin/certificates")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("email", learner.getEmail())
                        .param("courseId", course.getId().toString()))
                .andExpect(status().isConflict());

        saveSettings(boss, "Naira Saint");

        mockMvc.perform(post("/api/admin/certificates")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("email", learner.getEmail())
                        .param("courseId", course.getId().toString()))
                .andExpect(status().isConflict());

        enroll(learner, course);
        mockMvc.perform(post("/api/admin/certificates")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("email", learner.getEmail())
                        .param("courseId", course.getId().toString())
                        .param("override", "true")
                        .param("overrideReason", "Test setup"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.serial").value("SITP-" + Year.now().getValue() + "-000001"))
                .andExpect(jsonPath("$.holderName").value("Test Learner"))
                .andExpect(jsonPath("$.courseTitle").value("Freight Basics"))
                .andExpect(jsonPath("$.issuedByName").value("Boss Demo"));

        mockMvc.perform(post("/api/admin/certificates")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("email", learner.getEmail())
                        .param("courseId", course.getId().toString()))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/admin/certificates").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void eligibility_blocksNormalIssue_andOverrideNeedsAReason() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS, AccountType.OUTSIDER);
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        User learner = seedUser("learner", Role.TRAINEE, AccountType.INTERN);
        Course course = seedCourse(trainer, "Freight Basics");
        enroll(learner, course);
        jakarta.servlet.http.Cookie boss = login("boss@mail.com");
        jakarta.servlet.http.Cookie trainerCookie = login("trainer@mail.com");
        saveSettings(boss, "Naira Saint");

        mockMvc.perform(post("/api/admin/certificates")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("email", learner.getEmail())
                        .param("courseId", course.getId().toString()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("chapters are not complete")));

        mockMvc.perform(post("/api/admin/certificates")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("email", learner.getEmail())
                        .param("courseId", course.getId().toString())
                        .param("override", "true")
                        .param("overrideReason", "  "))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/admin/certificates")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("email", learner.getEmail())
                        .param("courseId", course.getId().toString())
                        .param("override", "true")
                        .param("overrideReason", "Prior learning and verified portfolio"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.issuedByOverride").value(true))
                .andExpect(jsonPath("$.overrideReason").value(
                        "Prior learning and verified portfolio"));

        mockMvc.perform(get("/api/notifications").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].type").value("CERTIFICATE_OVERRIDE_ISSUED"))
                .andExpect(jsonPath("$.items[0].courseId").value(course.getId()))
                .andExpect(jsonPath("$.items[0].learnerId").value(learner.getId()));

        mockMvc.perform(get("/api/notifications").cookie(trainerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].type").value("CERTIFICATE_OVERRIDE_ISSUED"));

        mockMvc.perform(get("/api/admin/certificates").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].issuedByOverride").value(true));
    }

    @Test
    void aNoExamCourse_earnsTheCertificateOnTheQuizAverage_andStoresTheSnapshot()
            throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS, AccountType.OUTSIDER);
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        User learner = seedUser("learner", Role.TRAINEE, AccountType.INTERN);
        Course course = seedCourse(trainer, "Freight Basics");
        Chapter chapter = chapterRepository.save(Chapter.builder()
                .title("First step")
                .position(1)
                .course(course)
                .build());
        Quiz quiz = seedQuiz(chapter);
        enroll(learner, course);
        codeRepository.save(RedeemableCode.builder()
                .code("CERT-" + course.getId() + "-" + learner.getId())
                .course(course)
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
        jakarta.servlet.http.Cookie boss = login("boss@mail.com");
        jakarta.servlet.http.Cookie learnerCookie = login("learner@mail.com");
        saveSettings(boss, "Naira Saint");

        mockMvc.perform(post("/api/chapters/" + chapter.getId() + "/quiz/submit")
                        .cookie(learnerCookie)
                        .contentType(FORM)
                        .param("answers[0].questionId", String.valueOf(firstQuestion(quiz).getId()))
                        .param("answers[0].optionIds[0]",
                                String.valueOf(correctOption(quiz).getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.graded").value(true))
                .andExpect(jsonPath("$.scorePercent").value(100));

        mockMvc.perform(post("/api/admin/certificates")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("email", learner.getEmail())
                        .param("courseId", course.getId().toString()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.issuedByOverride").value(false));

        mockMvc.perform(get("/api/admin/performance/learners/" + learner.getId() + "/results")
                        .cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(1))
                .andExpect(jsonPath("$.results[0].eligible").value(true))
                .andExpect(jsonPath("$.results[0].examExists").value(false))
                .andExpect(jsonPath("$.results[0].finalGradePercent").value(100.0))
                .andExpect(jsonPath("$.results[0].certificate.finalGradePercent").value(100.0))
                .andExpect(jsonPath("$.results[0].certificate.quizAveragePercent").value(100.0))
                .andExpect(jsonPath("$.results[0].certificate.examPercent")
                        .value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.results[0].certificate.requirementPercent").value(70))
                .andExpect(jsonPath("$.results[0].certificate.issuedByOverride").value(false));
    }

    @Test
    void serialsIncrement_andThePublicPageVerifiesWithoutASession() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS, AccountType.OUTSIDER);
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        User first = seedUser("first", Role.TRAINEE, AccountType.INTERN);
        User second = seedUser("second", Role.TRAINEE, AccountType.INTERN);
        Course course = seedCourse(trainer, "Freight Basics");
        Course other = seedCourse(trainer, "Customs English");
        enroll(first, course);
        enroll(second, other);
        jakarta.servlet.http.Cookie boss = login("boss@mail.com");
        saveSettings(boss, "Naira Saint");

        String firstSerial = "SITP-" + Year.now().getValue() + "-000001";
        String secondSerial = "SITP-" + Year.now().getValue() + "-000002";

        mockMvc.perform(post("/api/admin/certificates")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("email", first.getEmail())
                        .param("courseId", course.getId().toString())
                        .param("override", "true")
                        .param("overrideReason", "Test setup"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.serial").value(firstSerial));

        mockMvc.perform(post("/api/admin/certificates")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("email", second.getEmail())
                        .param("courseId", other.getId().toString())
                        .param("override", "true")
                        .param("overrideReason", "Test setup"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.serial").value(secondSerial));

        mockMvc.perform(get("/api/public/certificates/" + firstSerial))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serial").value(firstSerial))
                .andExpect(jsonPath("$.holderName").value("Test Learner"))
                .andExpect(jsonPath("$.courseTitle").value("Freight Basics"))
                .andExpect(jsonPath("$.signatoryName").value("Naira Saint"))
                .andExpect(jsonPath("$.signatoryTitle").value("Director of Training"))
                .andExpect(jsonPath("$.valid").value(true));

        mockMvc.perform(get("/api/public/certificates/SITP-1999-999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void anIssuedCertificate_keepsTheSettingsItWasIssuedWith() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS, AccountType.OUTSIDER);
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        User learner = seedUser("learner", Role.TRAINEE, AccountType.INTERN);
        Course course = seedCourse(trainer, "Freight Basics");
        enroll(learner, course);
        jakarta.servlet.http.Cookie boss = login("boss@mail.com");

        saveSettings(boss, "First Signatory");
        String serial = "SITP-" + Year.now().getValue() + "-000001";
        mockMvc.perform(post("/api/admin/certificates")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("email", learner.getEmail())
                        .param("courseId", course.getId().toString())
                        .param("override", "true")
                        .param("overrideReason", "Test setup"))
                .andExpect(status().isCreated());

        saveSettings(boss, "Second Signatory");

        mockMvc.perform(get("/api/public/certificates/" + serial))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.signatoryName").value("First Signatory"));
    }

    @Test
    void anAccountWithACertificate_cannotBeDeleted() throws Exception {
        cleanTables();
        User bossUser = seedUser("boss", Role.BOSS, AccountType.OUTSIDER);
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        User learner = seedUser("learner", Role.TRAINEE, AccountType.INTERN);
        Course course = seedCourse(trainer, "Freight Basics");
        enroll(learner, course);
        jakarta.servlet.http.Cookie boss = login("boss@mail.com");
        saveSettings(boss, "Naira Saint");

        mockMvc.perform(post("/api/admin/certificates")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("email", learner.getEmail())
                        .param("courseId", course.getId().toString())
                        .param("override", "true")
                        .param("overrideReason", "Test setup"))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/admin/users/" + learner.getId()).cookie(boss))
                .andExpect(status().isConflict());
    }

    @Test
    void mine_listsOnlyTheCallersCertificates_andNeedsASession() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS, AccountType.OUTSIDER);
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        User first = seedUser("first", Role.TRAINEE, AccountType.INTERN);
        User second = seedUser("second", Role.TRAINEE, AccountType.INTERN);
        Course course = seedCourse(trainer, "Freight Basics");
        Course other = seedCourse(trainer, "Customs English");
        enroll(first, course);
        enroll(second, other);
        jakarta.servlet.http.Cookie boss = login("boss@mail.com");
        saveSettings(boss, "Naira Saint");

        mockMvc.perform(post("/api/admin/certificates")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("email", first.getEmail())
                        .param("courseId", course.getId().toString())
                        .param("override", "true")
                        .param("overrideReason", "Test setup"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/admin/certificates")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("email", second.getEmail())
                        .param("courseId", other.getId().toString())
                        .param("override", "true")
                        .param("overrideReason", "Test setup"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/certificates/mine"))
                .andExpect(status().isUnauthorized());

        jakarta.servlet.http.Cookie firstCookie = login("first@mail.com");
        mockMvc.perform(get("/api/certificates/mine").cookie(firstCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].holderEmail").value("first@mail.com"))
                .andExpect(jsonPath("$[0].courseTitle").value("Freight Basics"));
    }

    @Test
    void deletingACourse_clearsItsCertificates() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS, AccountType.OUTSIDER);
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        User learner = seedUser("learner", Role.TRAINEE, AccountType.INTERN);
        Course course = seedCourse(trainer, "Freight Basics");
        enroll(learner, course);
        jakarta.servlet.http.Cookie boss = login("boss@mail.com");
        saveSettings(boss, "Naira Saint");

        mockMvc.perform(post("/api/admin/certificates")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("email", learner.getEmail())
                        .param("courseId", course.getId().toString())
                        .param("override", "true")
                        .param("overrideReason", "Test setup"))
                .andExpect(status().isCreated());

        jakarta.servlet.http.Cookie trainerCookie = login("trainer@mail.com");
        mockMvc.perform(delete("/api/courses/" + course.getId()).cookie(trainerCookie))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/admin/certificates").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void signatureAndLogo_areSaved_andFrozenOnEveryCertificate() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS, AccountType.OUTSIDER);
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        User learner = seedUser("learner", Role.TRAINEE, AccountType.INTERN);
        Course course = seedCourse(trainer, "Freight Basics");
        enroll(learner, course);
        jakarta.servlet.http.Cookie boss = login("boss@mail.com");

        String signature = "/api/media/pictures/pictures/signature.png";
        String logo = "/api/media/pictures/pictures/logo.png";
        mockMvc.perform(put("/api/admin/certificate-settings")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("institutionLine", "Servoo Infinity Training Platform")
                        .param("certificateTitle", "Certificate of Completion")
                        .param("signatoryName", "Naira Saint")
                        .param("signatoryTitle", "Director of Training")
                        .param("footerNote", "Issued by SITP")
                        .param("signatureUrl", signature)
                        .param("logoUrl", logo)
                        .param("logoMode", "BOTH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.signatureUrl").value(signature))
                .andExpect(jsonPath("$.logoUrl").value(logo))
                .andExpect(jsonPath("$.logoMode").value("BOTH"));

        String serial = "SITP-" + Year.now().getValue() + "-000001";
        mockMvc.perform(post("/api/admin/certificates")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("email", learner.getEmail())
                        .param("courseId", course.getId().toString())
                        .param("override", "true")
                        .param("overrideReason", "Test setup"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/public/certificates/" + serial))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.signatureUrl").value(signature))
                .andExpect(jsonPath("$.logoUrl").value(logo))
                .andExpect(jsonPath("$.logoMode").value("BOTH"));

        mockMvc.perform(put("/api/admin/certificate-settings")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("institutionLine", "Servoo Infinity Training Platform")
                        .param("certificateTitle", "Certificate of Completion")
                        .param("signatoryName", "Naira Saint")
                        .param("signatoryTitle", "Director of Training")
                        .param("signatureUrl", "/api/media/pictures/pictures/new-signature.png")
                        .param("logoUrl", "/api/media/pictures/pictures/new-logo.png")
                        .param("logoMode", "COMPANY_ONLY"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/public/certificates/" + serial))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.signatureUrl").value(signature))
                .andExpect(jsonPath("$.logoUrl").value(logo))
                .andExpect(jsonPath("$.logoMode").value("BOTH"));
    }

    @Test
    void courseTitleOverride_andLogoMode_areFrozenAtIssue() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS, AccountType.OUTSIDER);
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        User learner = seedUser("learner", Role.TRAINEE, AccountType.INTERN);
        Course course = seedCourse(trainer, "Freight Basics");
        enroll(learner, course);
        jakarta.servlet.http.Cookie boss = login("boss@mail.com");

        mockMvc.perform(put("/api/admin/certificate-settings")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("institutionLine", "Servoo Infinity Training Platform")
                        .param("certificateTitle", "Certificate of Completion")
                        .param("signatoryName", "Naira Saint")
                        .param("signatoryTitle", "Director of Training")
                        .param("logoMode", "BOTH"))
                .andExpect(status().isOk());

        String serial = "SITP-" + Year.now().getValue() + "-000001";
        mockMvc.perform(post("/api/admin/certificates")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("email", learner.getEmail())
                        .param("courseId", course.getId().toString())
                        .param("courseTitle", "Freight Basics — Advanced")
                        .param("override", "true")
                        .param("overrideReason", "Test setup"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.courseTitle").value("Freight Basics — Advanced"));

        mockMvc.perform(get("/api/public/certificates/" + serial))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courseTitle").value("Freight Basics — Advanced"))
                .andExpect(jsonPath("$.logoMode").value("BOTH"));

        mockMvc.perform(put("/api/admin/certificate-settings")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("institutionLine", "Servoo Infinity Training Platform")
                        .param("certificateTitle", "Certificate of Completion")
                        .param("signatoryName", "Naira Saint")
                        .param("signatoryTitle", "Director of Training")
                        .param("logoMode", "COMPANY_ONLY"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/public/certificates/" + serial))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courseTitle").value("Freight Basics — Advanced"))
                .andExpect(jsonPath("$.logoMode").value("BOTH"));
    }

    @Test
    void emailingACertificate_sendsTheSecureLink_andIsBossOnly() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS, AccountType.OUTSIDER);
        seedUser("assistant", Role.ADMIN_ASSISTANT, AccountType.OUTSIDER);
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        User learner = seedUser("learner", Role.TRAINEE, AccountType.INTERN);
        Course course = seedCourse(trainer, "Freight Basics");
        enroll(learner, course);
        jakarta.servlet.http.Cookie boss = login("boss@mail.com");
        jakarta.servlet.http.Cookie assistant = login("assistant@mail.com");
        saveSettings(boss, "Naira Saint");

        mockMvc.perform(post("/api/admin/certificates")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("email", learner.getEmail())
                        .param("courseId", course.getId().toString())
                        .param("override", "true")
                        .param("overrideReason", "Test setup"))
                .andExpect(status().isCreated());

        Long certificateId = certificateRepository.findAll().get(0).getId();

        mockMvc.perform(post("/api/admin/certificates/" + certificateId + "/email"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/admin/certificates/" + certificateId + "/email")
                        .cookie(assistant)
                        .param("format", "LINK"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/admin/certificates/" + certificateId + "/email")
                        .cookie(boss)
                        .param("format", "LINK"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/admin/certificates/" + certificateId + "/email")
                        .cookie(boss)
                        .param("format", "PDF"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/admin/certificates/999999/email")
                        .cookie(boss)
                        .param("format", "LINK"))
                .andExpect(status().isNotFound());
    }
}
