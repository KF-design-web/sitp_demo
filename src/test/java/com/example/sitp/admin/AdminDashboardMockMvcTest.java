package com.example.sitp.admin;

import com.example.sitp.access.model.RedeemableCode;
import com.example.sitp.access.model.RedeemableCodeStatus;
import com.example.sitp.access.repository.RedeemableCodeRepository;
import com.example.sitp.access.repository.SessionRepository;
import com.example.sitp.activity.repository.ActivityLogRepository;
import com.example.sitp.course.model.Audience;
import com.example.sitp.course.model.Category;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.CategoryRepository;
import com.example.sitp.course.repository.ChapterRepository;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.course.repository.CourseReviewLogRepository;
import com.example.sitp.payment.model.PaymentProof;
import com.example.sitp.payment.model.PaymentProofStatus;
import com.example.sitp.payment.repository.PaymentProofRepository;
import com.example.sitp.user.model.AccountType;
import com.example.sitp.user.model.Role;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import jakarta.servlet.http.Cookie;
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

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class AdminDashboardMockMvcTest {

    private static final String FORM = "application/x-www-form-urlencoded";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ActivityLogRepository activityLogRepository;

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
    private CategoryRepository categoryRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private void cleanTables() {
        activityLogRepository.deleteAll();
        reviewLogRepository.deleteAll();
        paymentProofRepository.deleteAll();
        codeRepository.deleteAll();
        sessionRepository.deleteAll();
        chapterRepository.deleteAll();
        courseRepository.deleteAll();
        categoryRepository.deleteAll();
        userRepository.deleteAll();
    }

    private User seedUser(String username, Role role) {
        return userRepository.save(User.builder()
                .email(username + "@mail.com")
                .username(username)
                .passwordHash(passwordEncoder.encode("password123"))
                .role(role)
                .accountType(role == Role.TRAINEE ? AccountType.OUTSIDER : AccountType.INTERN)
                .firstName("Test")
                .lastName(role.name())
                .enabled(true)
                .build());
    }

    private Category seedCategory(String name, String slug) {
        return categoryRepository.save(Category.builder().name(name).slug(slug).build());
    }

    private Course seedCourse(User trainer, String title, CourseStatus status, Category category) {
        return courseRepository.save(Course.builder()
                .title(title)
                .description("About " + title)
                .thumbnailUrl("https://cdn.test/" + title.replace(' ', '-') + ".jpg")
                .labels("tag")
                .targetAudience(Audience.OUTSIDER)
                .price(new BigDecimal("50000.00"))
                .trainer(trainer)
                .category(category)
                .status(status)
                .build());
    }

    private PaymentProof seedProof(User uploader, Course course, String amount,
                                   PaymentProofStatus status, User decidedBy) {
        return paymentProofRepository.save(PaymentProof.builder()
                .uploader(uploader)
                .course(course)
                .fileUrl("receipts/proof-" + amount + ".pdf")
                .amount(new BigDecimal(amount))
                .paymentMethod("MTN Mobile Money")
                .transactionReference("TX-" + amount)
                .status(status)
                .decidedAt(status == PaymentProofStatus.PENDING ? null : LocalDateTime.now())
                .decidedBy(decidedBy)
                .build());
    }

    private RedeemableCode seedCode(Course course, User claimant, String code,
                                    RedeemableCodeStatus status) {
        return codeRepository.save(RedeemableCode.builder()
                .code(code)
                .course(course)
                .claimant(claimant)
                .validityDays(30)
                .status(status)
                .redeemedAt(status == RedeemableCodeStatus.ACTIVE ? LocalDateTime.now() : null)
                .revokedAt(status == RedeemableCodeStatus.REVOKED ? LocalDateTime.now() : null)
                .build());
    }

    private Cookie loginAndGrabCookie(String email) throws Exception {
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
        return new Cookie(nameAndValue[0], nameAndValue[1]);
    }

    @Test
    void bossOverview_returnsTheLiveNumbersAndTheAttentionQueue() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS);
        User assistant = seedUser("assistant", Role.ADMIN_ASSISTANT);
        User trainer = seedUser("trainer", Role.TRAINER);
        User trainee = seedUser("trainee", Role.TRAINEE);

        Category category = seedCategory("Tech", "tech");
        Course approved = seedCourse(trainer, "Approved course", CourseStatus.APPROVED, category);
        seedCourse(trainer, "Pending course", CourseStatus.PENDING, null);

        seedProof(trainee, approved, "50000.00", PaymentProofStatus.APPROVED, assistant);
        seedProof(trainee, approved, "30000.00", PaymentProofStatus.PENDING, null);
        seedCode(approved, trainee, "CODE-ACTIVE", RedeemableCodeStatus.ACTIVE);
        seedCode(approved, null, "CODE-REVOKED", RedeemableCodeStatus.REVOKED);

        Cookie boss = loginAndGrabCookie("boss@mail.com");

        mockMvc.perform(get("/api/admin/dashboard/overview").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.money.collected").value(50000.00))
                .andExpect(jsonPath("$.money.awaiting").value(30000.00))
                .andExpect(jsonPath("$.money.pendingCount").value(1))
                .andExpect(jsonPath("$.people.total").value(4))
                .andExpect(jsonPath("$.people.byRole.BOSS").value(1))
                .andExpect(jsonPath("$.people.byRole.TRAINER").value(1))
                .andExpect(jsonPath("$.catalog.total").value(2))
                .andExpect(jsonPath("$.catalog.byStatus.APPROVED").value(1))
                .andExpect(jsonPath("$.catalog.byStatus.PENDING").value(1))
                .andExpect(jsonPath("$.catalog.uncategorised").value(1))
                .andExpect(jsonPath("$.catalog.categories[0].name").value("Tech"))
                .andExpect(jsonPath("$.catalog.categories[0].courses").value(1))
                .andExpect(jsonPath("$.access.total").value(2))
                .andExpect(jsonPath("$.access.active").value(1))
                .andExpect(jsonPath("$.access.claimed").value(1))
                .andExpect(jsonPath("$.attention.reviews", hasSize(1)))
                .andExpect(jsonPath("$.attention.payments", hasSize(1)))
                .andExpect(jsonPath("$.trainers", hasSize(1)))
                .andExpect(jsonPath("$.trainers[0].name").value("Test TRAINER"))
                .andExpect(jsonPath("$.trainers[0].courses").value(2))
                .andExpect(jsonPath("$.trainers[0].approved").value(1))
                .andExpect(jsonPath("$.trainers[0].revenue").value(50000.00))
                .andExpect(jsonPath("$.recentActivity").isArray());
    }

    @Test
    void assistantGetsOperations_butNotTheBossOverview() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS);
        seedUser("assistant", Role.ADMIN_ASSISTANT);
        User trainer = seedUser("trainer", Role.TRAINER);
        seedCourse(trainer, "Pending course", CourseStatus.PENDING, null);

        Cookie assistant = loginAndGrabCookie("assistant@mail.com");

        mockMvc.perform(get("/api/admin/dashboard/operations").cookie(assistant))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingReviews").value(1))
                .andExpect(jsonPath("$.pendingPayments").value(0))
                .andExpect(jsonPath("$.attention.reviews", hasSize(1)));

        mockMvc.perform(get("/api/admin/dashboard/overview").cookie(assistant))
                .andExpect(status().isForbidden());

        Cookie trainerCookie = loginAndGrabCookie("trainer@mail.com");
        mockMvc.perform(get("/api/admin/dashboard/operations").cookie(trainerCookie))
                .andExpect(status().isForbidden());
    }

    @Test
    void approvingACourse_writesWhoDidItAndWhen() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS);
        User trainer = seedUser("trainer", Role.TRAINER);
        Course pending = seedCourse(trainer, "Course to approve", CourseStatus.PENDING, null);

        Cookie boss = loginAndGrabCookie("boss@mail.com");

        mockMvc.perform(post("/api/admin/courses/" + pending.getId() + "/approve").cookie(boss))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/activity").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].action").value("COURSE_APPROVED"))
                .andExpect(jsonPath("$.items[0].actorName").value("Test BOSS"))
                .andExpect(jsonPath("$.items[0].actorRole").value("BOSS"))
                .andExpect(jsonPath("$.items[0].targetLabel").value("Course to approve"))
                .andExpect(jsonPath("$.items[0].source").value("RECORDED"))
                .andExpect(jsonPath("$.items[0].createdAt").isNotEmpty());

        mockMvc.perform(get("/api/admin/activity")
                        .param("action", "COURSE_APPROVED")
                        .cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)));
    }

    @Test
    void activity_isBossOnly() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS);
        seedUser("assistant", Role.ADMIN_ASSISTANT);

        Cookie assistant = loginAndGrabCookie("assistant@mail.com");

        mockMvc.perform(get("/api/admin/activity").cookie(assistant))
                .andExpect(status().isForbidden());
    }

    @Test
    void usersDirectory_isReadOnlySearchableAndOpenToBothAdminRoles() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS);
        seedUser("assistant", Role.ADMIN_ASSISTANT);
        seedUser("trainer", Role.TRAINER);
        seedUser("trainee", Role.TRAINEE);

        Cookie boss = loginAndGrabCookie("boss@mail.com");

        mockMvc.perform(get("/api/admin/users")
                        .param("search", "trainer")
                        .cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].username").value("trainer"))
                .andExpect(jsonPath("$.items[0].role").value("TRAINER"));

        mockMvc.perform(get("/api/admin/users")
                        .param("role", "TRAINEE")
                        .cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].username").value("trainee"));

        Cookie assistant = loginAndGrabCookie("assistant@mail.com");
        mockMvc.perform(get("/api/admin/users").cookie(assistant))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(4));

        Cookie trainer = loginAndGrabCookie("trainer@mail.com");
        mockMvc.perform(get("/api/admin/users").cookie(trainer))
                .andExpect(status().isForbidden());
    }

    @Test
    void emptyDatabase_overviewIsAllZeros() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS);
        Cookie boss = loginAndGrabCookie("boss@mail.com");

        mockMvc.perform(get("/api/admin/dashboard/overview").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.money.collected").value(0))
                .andExpect(jsonPath("$.money.awaiting").value(0))
                .andExpect(jsonPath("$.money.pendingCount").value(0))
                .andExpect(jsonPath("$.people.total").value(1))
                .andExpect(jsonPath("$.catalog.total").value(0))
                .andExpect(jsonPath("$.catalog.uncategorised").value(0))
                .andExpect(jsonPath("$.attention.reviews", hasSize(0)))
                .andExpect(jsonPath("$.attention.payments", hasSize(0)))
                .andExpect(jsonPath("$.trainers", hasSize(0)));
    }

    @Test
    void bossCreatesAUser_andThatUserCanSignIn() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS);
        seedUser("assistant", Role.ADMIN_ASSISTANT);
        Cookie boss = loginAndGrabCookie("boss@mail.com");

        mockMvc.perform(post("/api/admin/users")
                        .contentType(FORM)
                        .param("email", "newuser@mail.com")
                        .param("username", "newuser")
                        .param("password", "password123")
                        .param("firstName", "New")
                        .param("lastName", "User")
                        .param("role", "TRAINEE")
                        .param("accountType", "OUTSIDER")
                        .cookie(boss))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("newuser"))
                .andExpect(jsonPath("$.email").value("newuser@mail.com"))
                .andExpect(jsonPath("$.fullName").value("New User"))
                .andExpect(jsonPath("$.role").value("TRAINEE"))
                .andExpect(jsonPath("$.enabled").value(true));

        Cookie newUser = loginAndGrabCookie("newuser@mail.com");
        mockMvc.perform(get("/api/auth/me").cookie(newUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("newuser"));

        Cookie assistant = loginAndGrabCookie("assistant@mail.com");
        mockMvc.perform(post("/api/admin/users")
                        .contentType(FORM)
                        .param("email", "forbidden@mail.com")
                        .param("username", "forbidden")
                        .param("password", "password123")
                        .param("firstName", "No")
                        .param("lastName", "Way")
                        .param("role", "TRAINEE")
                        .param("accountType", "OUTSIDER")
                        .cookie(assistant))
                .andExpect(status().isForbidden());
    }

    @Test
    void bossDisablesAndEnablesAUser_sessionsDieWhileDisabled() throws Exception {
        cleanTables();
        User bossUser = seedUser("boss", Role.BOSS);
        User trainee = seedUser("trainee", Role.TRAINEE);
        seedUser("assistant", Role.ADMIN_ASSISTANT);

        Cookie boss = loginAndGrabCookie("boss@mail.com");
        Cookie traineeCookie = loginAndGrabCookie("trainee@mail.com");

        mockMvc.perform(post("/api/admin/users/" + trainee.getId() + "/status")
                        .param("enabled", "false")
                        .cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        mockMvc.perform(get("/api/auth/me").cookie(traineeCookie))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(FORM)
                        .param("email", "trainee@mail.com")
                        .param("password", "password123")
                        .param("captchaToken", "test-token"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/admin/users/" + trainee.getId() + "/status")
                        .param("enabled", "true")
                        .cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true));

        loginAndGrabCookie("trainee@mail.com");

        mockMvc.perform(post("/api/admin/users/" + bossUser.getId() + "/status")
                        .param("enabled", "false")
                        .cookie(boss))
                .andExpect(status().isConflict());

        Cookie assistant = loginAndGrabCookie("assistant@mail.com");
        mockMvc.perform(post("/api/admin/users/" + trainee.getId() + "/status")
                        .param("enabled", "false")
                        .cookie(assistant))
                .andExpect(status().isForbidden());
    }

    @Test
    void bossDeletesACleanUser_butHistoryAndBossAccountsAreProtected() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS);
        User clean = seedUser("clean", Role.TRAINEE);

        Cookie boss = loginAndGrabCookie("boss@mail.com");

        mockMvc.perform(delete("/api/admin/users/" + clean.getId()).cookie(boss))
                .andExpect(status().isNoContent());
        assertTrue(userRepository.findById(clean.getId()).isEmpty());

        User trainer = seedUser("trainer", Role.TRAINER);
        User withHistory = seedUser("history", Role.TRAINEE);
        Category category = seedCategory("Tech", "tech");
        Course course = seedCourse(trainer, "History course", CourseStatus.APPROVED, category);
        seedProof(withHistory, course, "10000.00", PaymentProofStatus.PENDING, null);

        mockMvc.perform(delete("/api/admin/users/" + withHistory.getId()).cookie(boss))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "This account has history (courses, payments, codes or notes). Disable it instead."));

        mockMvc.perform(delete("/api/admin/users/" + trainer.getId()).cookie(boss))
                .andExpect(status().isConflict());

        User bossUser = userRepository.findByUsername("boss").orElseThrow();
        mockMvc.perform(delete("/api/admin/users/" + bossUser.getId()).cookie(boss))
                .andExpect(status().isConflict());
    }

    @Test
    void revenueSeries_isBossOnlyFilterableAndBucketed() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS);
        User assistant = seedUser("assistant", Role.ADMIN_ASSISTANT);
        User trainer = seedUser("trainer", Role.TRAINER);
        User trainee = seedUser("trainee", Role.TRAINEE);
        Category category = seedCategory("Tech", "tech");
        Course course = seedCourse(trainer, "Revenue course", CourseStatus.APPROVED, category);
        seedProof(trainee, course, "50000.00", PaymentProofStatus.APPROVED, assistant);
        seedProof(trainee, course, "30000.00", PaymentProofStatus.PENDING, null);

        Cookie boss = loginAndGrabCookie("boss@mail.com");

        mockMvc.perform(get("/api/admin/dashboard/revenue")
                        .param("period", "30d")
                        .cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.period").value("30d"))
                .andExpect(jsonPath("$.granularity").value("DAY"))
                .andExpect(jsonPath("$.collected").value(50000.00))
                .andExpect(jsonPath("$.requested").value(80000.00))
                .andExpect(jsonPath("$.collectedCount").value(1))
                .andExpect(jsonPath("$.requestedCount").value(2))
                .andExpect(jsonPath("$.points", hasSize(30)))
                .andExpect(jsonPath("$.courses[0].name").value("Revenue course"))
                .andExpect(jsonPath("$.trainers[0].name").value("Test TRAINER"))
                .andExpect(jsonPath("$.learners[0].name").value("Test TRAINEE"));

        mockMvc.perform(get("/api/admin/dashboard/revenue")
                        .param("period", "30d")
                        .param("courseId", course.getId().toString())
                        .param("trainerId", trainer.getId().toString())
                        .param("learnerId", trainee.getId().toString())
                        .cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.collected").value(50000.00));

        Course other = seedCourse(trainer, "Other course", CourseStatus.APPROVED, category);
        mockMvc.perform(get("/api/admin/dashboard/revenue")
                        .param("period", "30d")
                        .param("courseId", other.getId().toString())
                        .cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.collected").value(0))
                .andExpect(jsonPath("$.requested").value(0))
                .andExpect(jsonPath("$.points", hasSize(30)));

        mockMvc.perform(get("/api/admin/dashboard/revenue")
                        .param("period", "7d")
                        .cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points", hasSize(7)));

        mockMvc.perform(get("/api/admin/dashboard/revenue")
                        .param("period", "12m")
                        .cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.granularity").value("MONTH"))
                .andExpect(jsonPath("$.points", hasSize(12)));

        Cookie assistantCookie = loginAndGrabCookie("assistant@mail.com");
        mockMvc.perform(get("/api/admin/dashboard/revenue").cookie(assistantCookie))
                .andExpect(status().isForbidden());
    }
}
