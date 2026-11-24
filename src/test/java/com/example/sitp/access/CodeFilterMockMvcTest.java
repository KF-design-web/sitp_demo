package com.example.sitp.access;

import com.example.sitp.access.model.RedeemableCode;
import com.example.sitp.access.model.RedeemableCodeStatus;
import com.example.sitp.access.repository.RedeemableCodeRepository;
import com.example.sitp.access.repository.SessionRepository;
import com.example.sitp.course.model.Audience;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.user.model.AccountType;
import com.example.sitp.user.model.Role;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class CodeFilterMockMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RedeemableCodeRepository codeRepository;

    @Autowired
    private SessionRepository sessionRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private void cleanTables() {
        codeRepository.deleteAll();
        sessionRepository.deleteAll();
        userRepository.deleteAll();
        courseRepository.deleteAll();
    }

    private User seedUser(String username, Role role) {
        return userRepository.save(User.builder()
                .email(username + "@mail.com")
                .username(username)
                .passwordHash(passwordEncoder.encode("Password123!"))
                .role(role)
                .accountType(AccountType.OUTSIDER)
                .firstName("Test")
                .lastName("User")
                .enabled(true)
                .build());
    }

    private Course seedCourse(String title) {
        return courseRepository.save(Course.builder()
                .title(title)
                .description("A course with codes")
                .price(new BigDecimal("49.90"))
                .targetAudience(Audience.OUTSIDER)
                .build());
    }

    private void seedCode(Course course, String code, String createdAt,
                          RedeemableCodeStatus status, User claimant, String revokedAt) {
        RedeemableCode saved = codeRepository.save(RedeemableCode.builder()
                .code(code)
                .course(course)
                .claimant(claimant)
                .status(status)
                .revokedAt(revokedAt == null ? null : LocalDateTime.parse(revokedAt))
                .build());
        jdbcTemplate.update("update redeemable_codes set created_at = ? where id = ?",
                Timestamp.valueOf(LocalDateTime.parse(createdAt)), saved.getId());
    }

    private void seedTable() {
        Course git = seedCourse("Git Foundations");
        Course docker = seedCourse("Docker Basics");
        User alice = seedUser("alice", Role.TRAINEE);
        User bob = seedUser("bob", Role.TRAINEE);
        seedUser("the.boss", Role.BOSS);
        seedCode(git, "GIT-AAAA1111", "2020-01-15T10:00:00",
                RedeemableCodeStatus.ACTIVE, null, null);
        seedCode(docker, "DOC-BBBB2222", "2021-06-10T10:00:00",
                RedeemableCodeStatus.ACTIVE, alice, null);
        seedCode(git, "GIT-CCCC3333", "2022-03-20T10:00:00",
                RedeemableCodeStatus.REVOKED, bob, "2022-04-01T10:00:00");
        seedCode(docker, "DOC-DDDD4444", "2023-09-05T10:00:00",
                RedeemableCodeStatus.REVOKED, null, "2023-10-05T10:00:00");
    }

    private Long courseId(String title) {
        return courseRepository.findAll().stream()
                .filter(course -> course.getTitle().equals(title))
                .findFirst()
                .orElseThrow()
                .getId();
    }

    private jakarta.servlet.http.Cookie loginAndGrabCookie(String email) throws Exception {
        String setCookie = mockMvc.perform(post("/api/auth/login")
                        .contentType("application/x-www-form-urlencoded")
                        .param("email", email)
                        .param("password", "Password123!")
                        .param("captchaToken", "test-token"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getHeader("Set-Cookie");
        String[] nameAndValue = setCookie.split(";", 2)[0].split("=", 2);
        return new jakarta.servlet.http.Cookie(nameAndValue[0], nameAndValue[1]);
    }

    @Test
    void listGuards_anonymous401_andTrainee403() throws Exception {
        cleanTables();
        seedTable();

        mockMvc.perform(get("/api/codes"))
                .andExpect(status().isUnauthorized());

        jakarta.servlet.http.Cookie trainee = loginAndGrabCookie("alice@mail.com");
        mockMvc.perform(get("/api/codes").cookie(trainee))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied."));
    }

    @Test
    void listNoFilters_returnsEveryCodeNewestFirst() throws Exception {
        cleanTables();
        seedTable();
        jakarta.servlet.http.Cookie boss = loginAndGrabCookie("the.boss@mail.com");

        mockMvc.perform(get("/api/codes").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].code").value("DOC-DDDD4444"))
                .andExpect(jsonPath("$[0].courseTitle").value("Docker Basics"))
                .andExpect(jsonPath("$[3].code").value("GIT-AAAA1111"));
    }

    @Test
    void listCourseFilter_narrowsToThatCourse() throws Exception {
        cleanTables();
        seedTable();
        jakarta.servlet.http.Cookie boss = loginAndGrabCookie("the.boss@mail.com");

        mockMvc.perform(get("/api/codes")
                        .param("courseId", String.valueOf(courseId("Git Foundations")))
                        .cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].code").value("GIT-CCCC3333"))
                .andExpect(jsonPath("$[1].code").value("GIT-AAAA1111"));
    }

    @Test
    void listStatusFilter_keepsOnlyTheRevokedRows() throws Exception {
        cleanTables();
        seedTable();
        jakarta.servlet.http.Cookie boss = loginAndGrabCookie("the.boss@mail.com");

        mockMvc.perform(get("/api/codes").param("status", "REVOKED").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].status").value("REVOKED"))
                .andExpect(jsonPath("$[1].status").value("REVOKED"))
                .andExpect(jsonPath("$[0].code").value("DOC-DDDD4444"))
                .andExpect(jsonPath("$[1].code").value("GIT-CCCC3333"));
    }

    @Test
    void listClaimedFilter_splitsClaimedFromUnclaimed() throws Exception {
        cleanTables();
        seedTable();
        jakarta.servlet.http.Cookie boss = loginAndGrabCookie("the.boss@mail.com");

        mockMvc.perform(get("/api/codes").param("claimed", "true").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].claimantUsername").value("bob"))
                .andExpect(jsonPath("$[1].claimantUsername").value("alice"));

        mockMvc.perform(get("/api/codes").param("claimed", "false").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].claimantUsername").doesNotExist())
                .andExpect(jsonPath("$[1].claimantUsername").doesNotExist());
    }

    @Test
    void listCreatedDateRange_keepsTheWindow() throws Exception {
        cleanTables();
        seedTable();
        jakarta.servlet.http.Cookie boss = loginAndGrabCookie("the.boss@mail.com");

        mockMvc.perform(get("/api/codes")
                        .param("createdFrom", "2021-01-01")
                        .param("createdTo", "2022-12-31")
                        .cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].code").value("GIT-CCCC3333"))
                .andExpect(jsonPath("$[1].code").value("DOC-BBBB2222"));
    }

    @Test
    void listRevokedDateRange_keepsTheWindowAndExposesTheDate() throws Exception {
        cleanTables();
        seedTable();
        jakarta.servlet.http.Cookie boss = loginAndGrabCookie("the.boss@mail.com");

        mockMvc.perform(get("/api/codes")
                        .param("revokedFrom", "2022-01-01")
                        .param("revokedTo", "2022-12-31")
                        .cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code").value("GIT-CCCC3333"))
                .andExpect(jsonPath("$[0].revokedAt").isNotEmpty());
    }

    @Test
    void listSearchAndClaimant_narrowByText() throws Exception {
        cleanTables();
        seedTable();
        jakarta.servlet.http.Cookie boss = loginAndGrabCookie("the.boss@mail.com");

        mockMvc.perform(get("/api/codes").param("search", "git").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].code").value("GIT-CCCC3333"))
                .andExpect(jsonPath("$[1].code").value("GIT-AAAA1111"));

        mockMvc.perform(get("/api/codes").param("claimant", "ali").cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code").value("DOC-BBBB2222"));
    }

    @Test
    void listBadRangeAndBadSort_earnTheHonest400() throws Exception {
        cleanTables();
        seedTable();
        jakarta.servlet.http.Cookie boss = loginAndGrabCookie("the.boss@mail.com");

        mockMvc.perform(get("/api/codes")
                        .param("createdFrom", "2023-01-01")
                        .param("createdTo", "2022-01-01")
                        .cookie(boss))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("The created-from date must not be after the created-to date."));

        mockMvc.perform(get("/api/codes").param("sort", "sideways").cookie(boss))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Sort must be newest or oldest."));
    }
}
