package com.example.sitp.admin;

import com.example.sitp.access.repository.RedeemableCodeRepository;
import com.example.sitp.access.repository.SessionRepository;
import com.example.sitp.certificate.model.Certificate;
import com.example.sitp.certificate.repository.CertificateCounterRepository;
import com.example.sitp.certificate.repository.CertificateRepository;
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
import com.example.sitp.rating.model.CourseRating;
import com.example.sitp.rating.repository.CourseRatingRepository;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class AdminPerformanceMockMvcTest {

    private static final String FORM = "application/x-www-form-urlencoded";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CourseRatingRepository ratingRepository;

    @Autowired
    private CertificateRepository certificateRepository;

    @Autowired
    private CertificateSettingsRepository settingsRepository;

    @Autowired
    private CertificateCounterRepository counterRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private ChapterProgressRepository progressRepository;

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
        ratingRepository.deleteAll();
        certificateRepository.deleteAll();
        settingsRepository.deleteAll();
        counterRepository.deleteAll();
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

    private User seedUser(String username, Role role, AccountType type,
                          String firstName, String lastName) {
        return userRepository.save(User.builder()
                .email(username + "@mail.com")
                .username(username)
                .passwordHash(passwordEncoder.encode("password123"))
                .role(role)
                .accountType(type)
                .firstName(firstName)
                .lastName(lastName)
                .enabled(true)
                .build());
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

    @Test
    void theBossSeesLearnerProgress_andTrainerRatings() throws Exception {
        cleanTables();
        User boss = seedUser("boss", Role.BOSS, AccountType.OUTSIDER, "Boss", "Demo");
        User assistant = seedUser("assistant", Role.ADMIN_ASSISTANT, AccountType.OUTSIDER,
                "Assist", "Demo");
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER,
                "Trainer", "One");
        User learner = seedUser("learner", Role.TRAINEE, AccountType.INTERN,
                "Learner", "One");
        User learnerTwo = seedUser("learner2", Role.TRAINEE, AccountType.INTERN,
                "Learner", "Two");

        Course course = courseRepository.save(Course.builder()
                .title("Freight Basics")
                .targetAudience(Audience.INTERN)
                .price(new BigDecimal("49.90"))
                .trainer(trainer)
                .status(CourseStatus.APPROVED)
                .build());
        Chapter firstChapter = chapterRepository.save(Chapter.builder()
                .title("First")
                .position(1)
                .course(course)
                .build());
        Chapter secondChapter = chapterRepository.save(Chapter.builder()
                .title("Second")
                .position(2)
                .course(course)
                .build());

        enrollmentRepository.save(Enrollment.builder()
                .user(learner)
                .course(course)
                .grantedAt(LocalDateTime.now())
                .build());
        enrollmentRepository.save(Enrollment.builder()
                .user(learnerTwo)
                .course(course)
                .grantedAt(LocalDateTime.now())
                .build());
        progressRepository.save(ChapterProgress.builder()
                .user(learner)
                .chapter(firstChapter)
                .status(ProgressStatus.COMPLETED)
                .positionSeconds(120)
                .lastWatchedAt(LocalDateTime.now())
                .build());
        progressRepository.save(ChapterProgress.builder()
                .user(learnerTwo)
                .chapter(firstChapter)
                .status(ProgressStatus.COMPLETED)
                .positionSeconds(120)
                .lastWatchedAt(LocalDateTime.now())
                .build());
        progressRepository.save(ChapterProgress.builder()
                .user(learnerTwo)
                .chapter(secondChapter)
                .status(ProgressStatus.COMPLETED)
                .positionSeconds(120)
                .lastWatchedAt(LocalDateTime.now())
                .build());

        certificateRepository.save(Certificate.builder()
                .serial("SITP-2026-000001")
                .holder(learner)
                .course(course)
                .issuedAt(LocalDateTime.now())
                .institutionLine("Servoo Infinity Training Platform")
                .certificateTitle("Certificate of Completion")
                .signatoryName("Naira Saint")
                .signatoryTitle("Director of Training")
                .build());

        ratingRepository.save(CourseRating.builder()
                .user(learner)
                .course(course)
                .stars(5)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build());
        ratingRepository.save(CourseRating.builder()
                .user(boss)
                .course(course)
                .stars(4)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build());

        mockMvc.perform(get("/api/admin/performance"))
                .andExpect(status().isUnauthorized());

        jakarta.servlet.http.Cookie assistantCookie = login("assistant@mail.com");
        mockMvc.perform(get("/api/admin/performance").cookie(assistantCookie))
                .andExpect(status().isForbidden());

        jakarta.servlet.http.Cookie bossCookie = login("boss@mail.com");
        mockMvc.perform(get("/api/admin/performance").cookie(bossCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.students.length()").value(2))
                .andExpect(jsonPath("$.students[0].name").value("Learner Two"))
                .andExpect(jsonPath("$.students[0].courses").value(1))
                .andExpect(jsonPath("$.students[0].completedChapters").value(2))
                .andExpect(jsonPath("$.students[0].totalChapters").value(2))
                .andExpect(jsonPath("$.students[0].progressPercent").value(100))
                .andExpect(jsonPath("$.students[0].certificates").value(0))
                .andExpect(jsonPath("$.students[0].chaptersComplete").value(true))
                .andExpect(jsonPath("$.students[0].certificateIssued").value(false))
                .andExpect(jsonPath("$.students[0].certificateEligible").value(false))
                .andExpect(jsonPath("$.students[0].certificateStatus")
                        .value("CHAPTERS_COMPLETE_TESTS_PENDING"))
                .andExpect(jsonPath("$.students[1].name").value("Learner One"))
                .andExpect(jsonPath("$.students[1].progressPercent").value(50))
                .andExpect(jsonPath("$.students[1].certificates").value(1))
                .andExpect(jsonPath("$.students[1].chaptersComplete").value(false))
                .andExpect(jsonPath("$.students[1].certificateIssued").value(true))
                .andExpect(jsonPath("$.students[1].certificateEligible").value(false))
                .andExpect(jsonPath("$.students[1].certificateStatus").value("ISSUED"))
                .andExpect(jsonPath("$.trainers.length()").value(1))
                .andExpect(jsonPath("$.trainers[0].name").value("Trainer One"))
                .andExpect(jsonPath("$.trainers[0].courses").value(1))
                .andExpect(jsonPath("$.trainers[0].approvedCourses").value(1))
                .andExpect(jsonPath("$.trainers[0].learners").value(2))
                .andExpect(jsonPath("$.trainers[0].averageRating").value(4.5))
                .andExpect(jsonPath("$.trainers[0].ratingCount").value(2));

        mockMvc.perform(get("/api/admin/performance").cookie(assistantCookie))
                .andExpect(status().isForbidden());
    }
}
