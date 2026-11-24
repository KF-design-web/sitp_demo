package com.example.sitp.course;

import com.example.sitp.access.repository.RedeemableCodeRepository;
import com.example.sitp.access.repository.SessionRepository;
import com.example.sitp.course.model.Audience;
import com.example.sitp.course.model.Chapter;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseReviewLog;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.ChapterRepository;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.course.repository.CourseReviewLogRepository;
import com.example.sitp.course.service.CourseService;
import com.example.sitp.payment.model.PaymentProof;
import com.example.sitp.payment.model.PaymentProofStatus;
import com.example.sitp.payment.repository.PaymentProofRepository;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class CourseReviewMockMvcTest {

    private static final String FORM = "application/x-www-form-urlencoded";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private CourseService courseService;

    @Autowired
    private CourseReviewLogRepository reviewLogRepository;

    @Autowired
    private ChapterRepository chapterRepository;

    @Autowired
    private RedeemableCodeRepository redeemableCodeRepository;

    @Autowired
    private SessionRepository sessionRepository;

    @Autowired
    private PaymentProofRepository paymentProofRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private void cleanTables() {
        reviewLogRepository.deleteAll();
        paymentProofRepository.deleteAll();
        redeemableCodeRepository.deleteAll();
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

    private Course seedCourse(User trainer, String title, CourseStatus status, Audience audience) {
        return courseRepository.save(Course.builder()
                .title(title)
                .description("About " + title)
                .thumbnailUrl("https://cdn.test/" + title.replace(' ', '-') + ".jpg")
                .labels("tag")
                .targetAudience(audience)
                .price(new BigDecimal("49.90"))
                .trainer(trainer)
                .status(status)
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
    void createdCourse_startsPending_andStaysOutOfTheCatalog() throws Exception {
        cleanTables();
        seedUser("trainer", Role.TRAINER);
        jakarta.servlet.http.Cookie trainer = loginAndGrabCookie("trainer@mail.com");

        mockMvc.perform(post("/api/courses/trainer")
                        .cookie(trainer)
                        .contentType(FORM)
                        .param("title", "Pending Git")
                        .param("targetAudience", "OUTSIDER")
                        .param("price", "49.90"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/courses/trainer/mine").cookie(trainer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("PENDING"));
    }

    @Test
    void bossApproves_thenTheCourseJoinsTheCatalog() throws Exception {
        cleanTables();
        User trainerUser = seedUser("trainer", Role.TRAINER);
        seedUser("boss", Role.BOSS);
        Course pending = seedCourse(trainerUser, "Waiting Course", CourseStatus.PENDING, Audience.OUTSIDER);

        jakarta.servlet.http.Cookie boss = loginAndGrabCookie("boss@mail.com");

        mockMvc.perform(get("/api/admin/courses/review").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(pending.getId()))
                .andExpect(jsonPath("$[0].trainerName").value("Test User"));

        mockMvc.perform(post("/api/admin/courses/" + pending.getId() + "/approve").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.reviewedAt").isNotEmpty());

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(pending.getId()));
    }

    @Test
    void history_keepsDecidedCourses_forBothReviewers_200() throws Exception {
        cleanTables();
        User trainerUser = seedUser("trainer", Role.TRAINER);
        seedUser("boss", Role.BOSS);
        seedUser("assistant", Role.ADMIN_ASSISTANT);
        seedCourse(trainerUser, "Pending Course", CourseStatus.PENDING, Audience.OUTSIDER);
        seedCourse(trainerUser, "Approved Course", CourseStatus.APPROVED, Audience.OUTSIDER);
        seedCourse(trainerUser, "Rejected Course", CourseStatus.REJECTED, Audience.OUTSIDER);

        jakarta.servlet.http.Cookie boss = loginAndGrabCookie("boss@mail.com");
        jakarta.servlet.http.Cookie assistant = loginAndGrabCookie("assistant@mail.com");

        mockMvc.perform(get("/api/admin/courses/history").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].status", containsInAnyOrder("PENDING", "APPROVED", "REJECTED")));

        mockMvc.perform(get("/api/admin/courses/history").cookie(assistant))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void eachDecision_isLogged_withReviewer_time_andReason() throws Exception {
        cleanTables();
        User trainerUser = seedUser("trainer", Role.TRAINER);
        User bossUser = seedUser("boss", Role.BOSS);
        bossUser.setFirstName("Boss");
        bossUser.setLastName("Reviewer");
        bossUser = userRepository.save(bossUser);
        User assistantUser = seedUser("assistant", Role.ADMIN_ASSISTANT);
        assistantUser.setFirstName("Awa");
        assistantUser.setLastName("Assistant");
        assistantUser = userRepository.save(assistantUser);
        Course kept = seedCourse(trainerUser, "Kept Course", CourseStatus.PENDING, Audience.OUTSIDER);
        Course sentBack = seedCourse(trainerUser, "Sent Back", CourseStatus.PENDING, Audience.OUTSIDER);

        jakarta.servlet.http.Cookie boss = loginAndGrabCookie("boss@mail.com");
        jakarta.servlet.http.Cookie assistant = loginAndGrabCookie("assistant@mail.com");

        mockMvc.perform(post("/api/admin/courses/" + kept.getId() + "/approve").cookie(boss))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/admin/courses/" + sentBack.getId() + "/reject")
                        .cookie(assistant)
                        .contentType(FORM)
                        .param("reason", "Add an episode."))
                .andExpect(status().isOk());

        List<CourseReviewLog> approval = reviewLogRepository.findByCourseIdOrderByIdDesc(kept.getId());
        assertEquals(1, approval.size());
        assertEquals(CourseStatus.APPROVED, approval.get(0).getDecision());
        assertEquals(bossUser.getId(), approval.get(0).getReviewer().getId());
        assertNull(approval.get(0).getNote());
        assertNotNull(approval.get(0).getDecidedAt());

        mockMvc.perform(get("/api/admin/courses/history").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + kept.getId() + ")].reviewedBy",
                        hasItem("Boss Reviewer")))
                .andExpect(jsonPath("$[?(@.id == " + sentBack.getId() + ")].reviewedBy",
                        hasItem("Awa Assistant")));

        List<CourseReviewLog> rejection = reviewLogRepository.findByCourseIdOrderByIdDesc(sentBack.getId());
        assertEquals(1, rejection.size());
        assertEquals(CourseStatus.REJECTED, rejection.get(0).getDecision());
        assertEquals(assistantUser.getId(), rejection.get(0).getReviewer().getId());
        assertEquals("Add an episode.", rejection.get(0).getNote());
        assertEquals(courseRepository.findById(sentBack.getId()).orElseThrow().getReviewedAt(),
                rejection.get(0).getDecidedAt());

        jakarta.servlet.http.Cookie trainer = loginAndGrabCookie("trainer@mail.com");
        mockMvc.perform(post("/api/courses/" + sentBack.getId() + "/submit").cookie(trainer))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/admin/courses/" + sentBack.getId() + "/approve").cookie(boss))
                .andExpect(status().isOk());

        List<CourseReviewLog> secondLook = reviewLogRepository.findByCourseIdOrderByIdDesc(sentBack.getId());
        assertEquals(2, secondLook.size());
        assertEquals(CourseStatus.APPROVED, secondLook.get(0).getDecision());
        assertEquals(CourseStatus.REJECTED, secondLook.get(1).getDecision());

        mockMvc.perform(get("/api/admin/courses/history").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + sentBack.getId() + ")].reviewedBy",
                        hasItem("Boss Reviewer")));
    }

    @Test
    void legacyDecisionsWithoutTimestamp_getStampedOnce_andPendingStaysUndated() {
        cleanTables();
        User trainerUser = seedUser("trainer", Role.TRAINER);
        Course approved = seedCourse(trainerUser, "Legacy Approved", CourseStatus.APPROVED, Audience.OUTSIDER);
        Course rejected = seedCourse(trainerUser, "Legacy Rejected", CourseStatus.REJECTED, Audience.OUTSIDER);
        Course pending = seedCourse(trainerUser, "Still Pending", CourseStatus.PENDING, Audience.OUTSIDER);

        assertEquals(2, courseService.backfillLegacyReviewedAt());
        assertEquals(0, courseService.backfillLegacyReviewedAt());

        assertEquals(CourseService.LEGACY_REVIEW_STAMP,
                courseRepository.findById(approved.getId()).orElseThrow().getReviewedAt());
        assertEquals(CourseService.LEGACY_REVIEW_STAMP,
                courseRepository.findById(rejected.getId()).orElseThrow().getReviewedAt());
        assertNull(courseRepository.findById(pending.getId()).orElseThrow().getReviewedAt());
    }

    @Test
    void assistantRejects_withReason_thenTrainerReadsIt_andResubmits() throws Exception {
        cleanTables();
        User trainerUser = seedUser("trainer", Role.TRAINER);
        seedUser("assistant", Role.ADMIN_ASSISTANT);
        Course pending = seedCourse(trainerUser, "Thin Course", CourseStatus.PENDING, Audience.OUTSIDER);

        jakarta.servlet.http.Cookie assistant = loginAndGrabCookie("assistant@mail.com");

        mockMvc.perform(post("/api/admin/courses/" + pending.getId() + "/reject")
                        .cookie(assistant)
                        .contentType(FORM)
                        .param("reason", "Add an episode before publishing."))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.reviewNote").value("Add an episode before publishing."));

        jakarta.servlet.http.Cookie trainer = loginAndGrabCookie("trainer@mail.com");

        mockMvc.perform(get("/api/courses/trainer/mine").cookie(trainer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reviewNote").value("Add an episode before publishing."));

        mockMvc.perform(post("/api/courses/" + pending.getId() + "/submit").cookie(trainer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.reviewNote").doesNotExist());
    }

    @Test
    void rejectWithoutReason_earnsTheHonest400() throws Exception {
        cleanTables();
        User trainerUser = seedUser("trainer", Role.TRAINER);
        seedUser("assistant", Role.ADMIN_ASSISTANT);
        Course pending = seedCourse(trainerUser, "Needs Work", CourseStatus.PENDING, Audience.OUTSIDER);

        jakarta.servlet.http.Cookie assistant = loginAndGrabCookie("assistant@mail.com");

        mockMvc.perform(post("/api/admin/courses/" + pending.getId() + "/reject")
                        .cookie(assistant)
                        .contentType(FORM)
                        .param("reason", "   "))
                .andExpect(status().isBadRequest());
    }

    @Test
    void contentEdit_reopensReview_butPriceAloneDoesNot() throws Exception {
        cleanTables();
        User trainerUser = seedUser("trainer", Role.TRAINER);
        Course approved = seedCourse(trainerUser, "Approved Course", CourseStatus.APPROVED, Audience.OUTSIDER);

        jakarta.servlet.http.Cookie trainer = loginAndGrabCookie("trainer@mail.com");

        mockMvc.perform(put("/api/courses/" + approved.getId())
                        .cookie(trainer)
                        .contentType(FORM)
                        .param("title", "Approved Course")
                        .param("description", "About Approved Course")
                        .param("thumbnailUrl", "https://cdn.test/Approved-Course.jpg")
                        .param("labels", "tag")
                        .param("price", "59.90"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(put("/api/courses/" + approved.getId())
                        .cookie(trainer)
                        .contentType(FORM)
                        .param("title", "Renamed Course")
                        .param("description", "About Approved Course")
                        .param("thumbnailUrl", "https://cdn.test/Approved-Course.jpg")
                        .param("labels", "tag")
                        .param("price", "59.90"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void episodeChange_sendsAnApprovedCourseBackToPending() throws Exception {
        cleanTables();
        User trainerUser = seedUser("trainer", Role.TRAINER);
        Course approved = seedCourse(trainerUser, "Curric Course", CourseStatus.APPROVED, Audience.OUTSIDER);
        Chapter chapter = chapterRepository.save(Chapter.builder()
                .title("Episode 1")
                .position(1)
                .course(approved)
                .build());

        jakarta.servlet.http.Cookie trainer = loginAndGrabCookie("trainer@mail.com");

        mockMvc.perform(put("/api/chapters/" + chapter.getId())
                        .cookie(trainer)
                        .contentType(FORM)
                        .param("title", "Episode 1 (rewritten)")
                        .param("position", "1"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/courses/trainer/mine").cookie(trainer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("PENDING"));
    }

    @Test
    void trainerPayments_areScopedToTheirOwnCourses() throws Exception {
        cleanTables();
        User trainerA = seedUser("trainera", Role.TRAINER);
        User trainerB = seedUser("trainerb", Role.TRAINER);
        User buyer = seedUser("buyer", Role.TRAINEE);
        seedUser("boss", Role.BOSS);
        Course courseA = seedCourse(trainerA, "Course A", CourseStatus.APPROVED, Audience.OUTSIDER);
        Course courseB = seedCourse(trainerB, "Course B", CourseStatus.APPROVED, Audience.OUTSIDER);

        paymentProofRepository.save(PaymentProof.builder()
                .uploader(buyer)
                .course(courseA)
                .fileUrl("receipts/a.png")
                .amount(new BigDecimal("49.90"))
                .paymentMethod("MTN Mobile Money")
                .status(PaymentProofStatus.PENDING)
                .build());
        paymentProofRepository.save(PaymentProof.builder()
                .uploader(buyer)
                .course(courseB)
                .fileUrl("receipts/b.png")
                .amount(new BigDecimal("59.90"))
                .paymentMethod("Orange Money")
                .status(PaymentProofStatus.APPROVED)
                .build());

        jakarta.servlet.http.Cookie trainer = loginAndGrabCookie("trainera@mail.com");

        mockMvc.perform(get("/api/payment-proofs/trainer").cookie(trainer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].courseTitle").value("Course A"))
                .andExpect(jsonPath("$[0].amount").value(49.90));

        mockMvc.perform(get("/api/admin/courses/review").cookie(trainer))
                .andExpect(status().isForbidden());
    }

    @Test
    void trainerDetail_carriesTheStatus_andTheReason() throws Exception {
        cleanTables();
        User trainerUser = seedUser("trainer", Role.TRAINER);
        seedUser("boss", Role.BOSS);
        Course pending = seedCourse(trainerUser, "Detail Course", CourseStatus.PENDING, Audience.OUTSIDER);

        jakarta.servlet.http.Cookie boss = loginAndGrabCookie("boss@mail.com");
        mockMvc.perform(post("/api/admin/courses/" + pending.getId() + "/reject")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("reason", "Explain the audience."))
                .andExpect(status().isOk());

        jakarta.servlet.http.Cookie trainer = loginAndGrabCookie("trainer@mail.com");
        mockMvc.perform(get("/api/courses/trainer/" + pending.getId()).cookie(trainer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.reviewNote").value("Explain the audience."));
    }

    @Test
    void nonReviewers_cannotReadTheQueue() throws Exception {
        cleanTables();
        seedUser("buyer", Role.TRAINEE);
        jakarta.servlet.http.Cookie buyer = loginAndGrabCookie("buyer@mail.com");

        mockMvc.perform(get("/api/admin/courses/review").cookie(buyer))
                .andExpect(status().isForbidden());
    }
}
