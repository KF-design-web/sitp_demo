package com.example.sitp.progress;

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
import com.example.sitp.progress.model.Enrollment;
import com.example.sitp.progress.repository.ChapterProgressRepository;
import com.example.sitp.progress.repository.EnrollmentRepository;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class ProgressMockMvcTest {

    private static final String FORM = "application/x-www-form-urlencoded";

    @Autowired
    private MockMvc mockMvc;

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

    private User seedUser(String username, Role role, AccountType accountType) {
        return userRepository.save(User.builder()
                .email(username + "@mail.com")
                .username(username)
                .passwordHash(passwordEncoder.encode("password123"))
                .role(role)
                .accountType(accountType)
                .firstName("Test")
                .lastName("User")
                .enabled(true)
                .build());
    }

    private Course seedCourse(User trainer, String title) {
        return courseRepository.save(Course.builder()
                .title(title)
                .description("About " + title)
                .targetAudience(Audience.OUTSIDER)
                .price(new BigDecimal("49.90"))
                .trainer(trainer)
                .status(CourseStatus.APPROVED)
                .build());
    }

    private Chapter seedChapter(Course course, String title, int position) {
        return chapterRepository.save(Chapter.builder()
                .title(title)
                .position(position)
                .course(course)
                .build());
    }

    private RedeemableCode grant(User learner, Course course) {
        return codeRepository.save(RedeemableCode.builder()
                .code("GRANT-" + course.getId() + "-" + learner.getId())
                .course(course)
                .claimant(learner)
                .status(RedeemableCodeStatus.ACTIVE)
                .redeemedAt(LocalDateTime.now())
                .build());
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

    @Test
    void savingProgress_createsTheEnrollmentRow() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        User learner = seedUser("learner", Role.TRAINEE, AccountType.OUTSIDER);
        Course course = seedCourse(trainer, "Freight Basics");
        Chapter chapter = seedChapter(course, "First step", 1);
        grant(learner, course);
        jakarta.servlet.http.Cookie cookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(put("/api/chapters/" + chapter.getId() + "/progress")
                        .cookie(cookie)
                        .contentType(FORM)
                        .param("status", "IN_PROGRESS")
                        .param("positionSeconds", "90"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chapterId").value(chapter.getId()))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.positionSeconds").value(90));

        List<Enrollment> rows = enrollmentRepository.findByUserId(learner.getId());
        assertEquals(1, rows.size());
        assertEquals(course.getId(), rows.get(0).getCourse().getId());
    }

    @Test
    void completingEpisodes_drivesThePercentAndTheResumeEpisode() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        User learner = seedUser("learner", Role.TRAINEE, AccountType.OUTSIDER);
        Course course = seedCourse(trainer, "Freight Basics");
        Chapter first = seedChapter(course, "First step", 1);
        Chapter second = seedChapter(course, "Second step", 2);
        grant(learner, course);
        jakarta.servlet.http.Cookie cookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(put("/api/chapters/" + first.getId() + "/progress")
                        .cookie(cookie)
                        .contentType(FORM)
                        .param("status", "COMPLETED")
                        .param("positionSeconds", "600"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/courses/" + course.getId() + "/progress").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.percent").value(50))
                .andExpect(jsonPath("$.completedChapters").value(1))
                .andExpect(jsonPath("$.totalChapters").value(2))
                .andExpect(jsonPath("$.resumeChapterId").value(second.getId()))
                .andExpect(jsonPath("$.chapters[0].status").value("COMPLETED"))
                .andExpect(jsonPath("$.chapters[1].status").value("NOT_STARTED"));

        mockMvc.perform(get("/api/courses/mine").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].progressPercent").value(50))
                .andExpect(jsonPath("$[0].firstChapterId").value(second.getId()));
    }

    @Test
    void resumeSkipsEpisodesWithoutAVideo() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        User learner = seedUser("learner", Role.TRAINEE, AccountType.OUTSIDER);
        Course course = seedCourse(trainer, "Freight Basics");
        seedChapter(course, "Read-only intro", 1);
        Chapter playable = chapterRepository.save(Chapter.builder()
                .title("Watch this")
                .position(2)
                .course(course)
                .videoUrl("https://youtu.be/THuLoG1oo2k")
                .build());
        seedChapter(course, "Closing notes", 3);
        grant(learner, course);
        jakarta.servlet.http.Cookie cookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(get("/api/courses/mine").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].firstChapterId").value(playable.getId()));

        mockMvc.perform(get("/api/courses/" + course.getId() + "/progress").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resumeChapterId").value(playable.getId()));
    }

    @Test
    void aCompletedEpisode_staysCompleted() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        User learner = seedUser("learner", Role.TRAINEE, AccountType.OUTSIDER);
        Course course = seedCourse(trainer, "Freight Basics");
        Chapter chapter = seedChapter(course, "First step", 1);
        grant(learner, course);
        jakarta.servlet.http.Cookie cookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(put("/api/chapters/" + chapter.getId() + "/progress")
                        .cookie(cookie)
                        .contentType(FORM)
                        .param("status", "COMPLETED")
                        .param("positionSeconds", "600"))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/chapters/" + chapter.getId() + "/progress")
                        .cookie(cookie)
                        .contentType(FORM)
                        .param("status", "IN_PROGRESS")
                        .param("positionSeconds", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.positionSeconds").value(600));
    }

    @Test
    void aNegativePosition_isClampedToZero() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        User learner = seedUser("learner", Role.TRAINEE, AccountType.OUTSIDER);
        Course course = seedCourse(trainer, "Freight Basics");
        Chapter chapter = seedChapter(course, "First step", 1);
        grant(learner, course);
        jakarta.servlet.http.Cookie cookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(put("/api/chapters/" + chapter.getId() + "/progress")
                        .cookie(cookie)
                        .contentType(FORM)
                        .param("status", "IN_PROGRESS")
                        .param("positionSeconds", "-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.positionSeconds").value(0));
    }

    @Test
    void savingProgress_withoutAGrant_isForbidden() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        seedUser("learner", Role.TRAINEE, AccountType.OUTSIDER);
        Course course = seedCourse(trainer, "Freight Basics");
        Chapter chapter = seedChapter(course, "First step", 1);
        jakarta.servlet.http.Cookie cookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(put("/api/chapters/" + chapter.getId() + "/progress")
                        .cookie(cookie)
                        .contentType(FORM)
                        .param("positionSeconds", "12"))
                .andExpect(status().isForbidden());

        assertTrue(enrollmentRepository.findAll().isEmpty());
        assertTrue(progressRepository.findAll().isEmpty());
    }

    @Test
    void unknownChapter_isNotFound_andAnUnknownStatusIsRejected() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER, AccountType.OUTSIDER);
        User learner = seedUser("learner", Role.TRAINEE, AccountType.OUTSIDER);
        Course course = seedCourse(trainer, "Freight Basics");
        Chapter chapter = seedChapter(course, "First step", 1);
        grant(learner, course);
        jakarta.servlet.http.Cookie cookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(put("/api/chapters/999999/progress")
                        .cookie(cookie)
                        .contentType(FORM)
                        .param("positionSeconds", "5"))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/chapters/" + chapter.getId() + "/progress")
                        .cookie(cookie)
                        .contentType(FORM)
                        .param("status", "HALF_DONE"))
                .andExpect(status().isBadRequest());
    }
}
