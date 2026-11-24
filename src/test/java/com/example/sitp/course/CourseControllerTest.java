package com.example.sitp.course;

import com.example.sitp.course.model.Audience;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.access.model.RedeemableCode;
import com.example.sitp.access.model.RedeemableCodeStatus;
import com.example.sitp.user.model.AccountType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class CourseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private com.example.sitp.course.repository.ChapterRepository chapterRepository;


    @Autowired
    private com.example.sitp.access.repository.SessionRepository sessionRepository;

    @Autowired
    private com.example.sitp.user.repository.UserRepository userRepository;

    @Autowired
    private com.example.sitp.access.repository.RedeemableCodeRepository redeemableCodeRepository;

    private void cleanTables() {
        redeemableCodeRepository.deleteAll();
        sessionRepository.deleteAll();
        userRepository.deleteAll();
        chapterRepository.deleteAll();
        courseRepository.deleteAll();
    }

    private Course course(String title, Audience audience) {
        return Course.builder()
                .title(title)
                .description("A course called " + title)
                .targetAudience(audience)
                .build();
    }

    @Test
    void loggedOutVisitor_gets200AndTheList() throws Exception {
        cleanTables();

        courseRepository.save(course("Spring Boot Basics", Audience.INTERN));
        courseRepository.save(course("Advanced Git", Audience.OUTSIDER));

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].title",
                        hasItem("Spring Boot Basics")))
                .andExpect(jsonPath("$[*].title", hasItem("Advanced Git")))
                .andExpect(jsonPath("$[*].targetAudience",
                        hasItem("INTERN")))
                .andExpect(jsonPath("$[*].targetAudience",
                        hasItem("OUTSIDER")));

    }

    @Test
    void loggedOutVisitor_seesNoPriceLine_ever() throws Exception {
        cleanTables();
        courseRepository.save(Course.builder()
                .title("Advanced Git")
                .description("Branches without fear")
                .price(new java.math.BigDecimal("49.90"))
                .targetAudience(Audience.OUTSIDER)
                .build());

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].price").doesNotExist())
                .andExpect(jsonPath("$[*].priceVisible").value(false));
    }

    @Test
    void loggedInMember_seesThePriceLine_theGateRuleCashedIn() throws Exception {
        cleanTables();
        courseRepository.save(Course.builder()
                .title("Advanced Git")
                .description("Branches without fear")
                .price(new java.math.BigDecimal("49.90"))
                .targetAudience(Audience.OUTSIDER)
                .build());

        registerAna();
        jakarta.servlet.http.Cookie cookie = loginAndGrabCookie();

        mockMvc.perform(get("/api/courses").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].priceVisible").value(true))
                .andExpect(jsonPath("$[0].price").value(49.90));
    }

    private void registerAna() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/auth/register")
                        .contentType("application/x-www-form-urlencoded")
                        .param("email", "ana@mail.com")
                        .param("username", "ana")
                        .param("firstName", "Ana")
                        .param("lastName", "Example")
                        .param("password", "password123")
                        .param("passwordConfirm", "password123")
                        .param("captchaToken", "test-token"))
                .andExpect(status().isCreated());

        var ana = userRepository.findByUsername("ana").orElseThrow();
        ana.setEnabled(true);
        userRepository.save(ana);
    }

    private jakarta.servlet.http.Cookie loginAndGrabCookie() throws Exception {
        String setCookie = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/auth/login")
                        .contentType("application/x-www-form-urlencoded")
                        .param("email", "ana@mail.com")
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
    void emptyCatalog_answersEmptyList_not404() throws Exception {
        cleanTables();

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(content().string("[]"));
    }

    @Test
    void myCourses_listsEachCourseOnce_andOneValidInternCodeOpensEveryInternCourse() throws Exception {
        cleanTables();

        Course hr = courseRepository.save(course("HR Essentials", Audience.INTERN));
        Course docs = courseRepository.save(course("Freight Documentation", Audience.INTERN));
        courseRepository.save(course("Git Foundations", Audience.OUTSIDER));

        registerAna();
        var ana = userRepository.findByUsername("ana").orElseThrow();
        ana.setAccountType(AccountType.INTERN);
        userRepository.save(ana);

        redeemableCodeRepository.save(RedeemableCode.builder()
                .code("HRE-OLD00000")
                .course(hr)
                .claimant(ana)
                .status(RedeemableCodeStatus.ACTIVE)
                .redeemedAt(java.time.LocalDateTime.now().minusDays(40))
                .validityDays(30)
                .build());
        redeemableCodeRepository.save(RedeemableCode.builder()
                .code("HRE-NEW00000")
                .course(hr)
                .claimant(ana)
                .status(RedeemableCodeStatus.ACTIVE)
                .redeemedAt(java.time.LocalDateTime.now())
                .validityDays(30)
                .build());

        jakarta.servlet.http.Cookie cookie = loginAndGrabCookie();

        mockMvc.perform(get("/api/courses/mine").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].courseTitle").value("HR Essentials"))
                .andExpect(jsonPath("$[1].courseTitle").value("Freight Documentation"))
                .andExpect(jsonPath("$[0].accessValid").value(true))
                .andExpect(jsonPath("$[1].accessValid").value(true))
                .andExpect(jsonPath("$[0].accessUntil").value(matchesPattern("(29|30) days left")))
                .andExpect(jsonPath("$[1].accessUntil").value(matchesPattern("(29|30) days left")));
    }
}
