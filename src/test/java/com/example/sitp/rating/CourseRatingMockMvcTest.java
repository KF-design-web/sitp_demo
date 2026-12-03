package com.example.sitp.rating;

import com.example.sitp.access.model.RedeemableCode;
import com.example.sitp.access.model.RedeemableCodeStatus;
import com.example.sitp.access.repository.RedeemableCodeRepository;
import com.example.sitp.access.repository.SessionRepository;
import com.example.sitp.certificate.repository.CertificateCounterRepository;
import com.example.sitp.certificate.repository.CertificateRepository;
import com.example.sitp.certificate.repository.CertificateSettingsRepository;
import com.example.sitp.course.model.Audience;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.ChapterNoteRepository;
import com.example.sitp.course.repository.ChapterRepository;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.course.repository.CourseReviewLogRepository;
import com.example.sitp.payment.repository.PaymentProofRepository;
import com.example.sitp.progress.repository.ChapterProgressRepository;
import com.example.sitp.progress.repository.EnrollmentRepository;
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
class CourseRatingMockMvcTest {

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

    private void grant(User learner, Course course) {
        codeRepository.save(RedeemableCode.builder()
                .code("RATE-" + learner.getUsername() + "-" + course.getId())
                .course(course)
                .claimant(learner)
                .status(RedeemableCodeStatus.ACTIVE)
                .redeemedAt(LocalDateTime.now())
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
    void rating_needsASession_andAccess_toTheCourse() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        User learner = seedUser("learner", Role.TRAINEE, AccountType.INTERN);
        Course course = seedCourse(trainer, "Freight Basics");

        mockMvc.perform(get("/api/courses/" + course.getId() + "/rating"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/courses/" + course.getId() + "/rating")
                        .contentType(FORM)
                        .param("stars", "5"))
                .andExpect(status().isUnauthorized());

        jakarta.servlet.http.Cookie learnerCookie = login("learner@mail.com");
        mockMvc.perform(post("/api/courses/" + course.getId() + "/rating")
                        .cookie(learnerCookie)
                        .contentType(FORM)
                        .param("stars", "5"))
                .andExpect(status().isForbidden());

        grant(learner, course);
        mockMvc.perform(post("/api/courses/" + course.getId() + "/rating")
                        .cookie(learnerCookie)
                        .contentType(FORM)
                        .param("stars", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.average").value(5.0))
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.myStars").value(5));
    }

    @Test
    void stars_areOneToFive_andOneRatingPerLearnerMovesTheAverage() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        User first = seedUser("first", Role.TRAINEE, AccountType.INTERN);
        User second = seedUser("second", Role.TRAINEE, AccountType.INTERN);
        Course course = seedCourse(trainer, "Freight Basics");
        grant(first, course);
        grant(second, course);
        jakarta.servlet.http.Cookie firstCookie = login("first@mail.com");
        jakarta.servlet.http.Cookie secondCookie = login("second@mail.com");

        mockMvc.perform(post("/api/courses/" + course.getId() + "/rating")
                        .cookie(firstCookie)
                        .contentType(FORM)
                        .param("stars", "0"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/courses/" + course.getId() + "/rating")
                        .cookie(firstCookie)
                        .contentType(FORM)
                        .param("stars", "6"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/courses/" + course.getId() + "/rating")
                        .cookie(firstCookie)
                        .contentType(FORM)
                        .param("stars", "5")
                        .param("comment", "Clear and practical."))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.average").value(5.0))
                .andExpect(jsonPath("$.count").value(1));

        mockMvc.perform(post("/api/courses/" + course.getId() + "/rating")
                        .cookie(secondCookie)
                        .contentType(FORM)
                        .param("stars", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.average").value(4.0))
                .andExpect(jsonPath("$.count").value(2));

        mockMvc.perform(post("/api/courses/" + course.getId() + "/rating")
                        .cookie(firstCookie)
                        .contentType(FORM)
                        .param("stars", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.average").value(2.0))
                .andExpect(jsonPath("$.count").value(2));

        mockMvc.perform(get("/api/courses/" + course.getId() + "/rating")
                        .cookie(firstCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.myStars").value(1))
                .andExpect(jsonPath("$.myComment").doesNotExist())
                .andExpect(jsonPath("$.count").value(2));
    }

    @Test
    void aRatingIsRefused_whenTheCourseIsNotOpen() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        User learner = seedUser("learner", Role.TRAINEE, AccountType.INTERN);
        Course course = seedCourse(trainer, "Freight Basics");
        grant(learner, course);
        course.setStatus(CourseStatus.PENDING);
        courseRepository.save(course);
        jakarta.servlet.http.Cookie learnerCookie = login("learner@mail.com");

        mockMvc.perform(post("/api/courses/" + course.getId() + "/rating")
                        .cookie(learnerCookie)
                        .contentType(FORM)
                        .param("stars", "5"))
                .andExpect(status().isNotFound());
    }
}
