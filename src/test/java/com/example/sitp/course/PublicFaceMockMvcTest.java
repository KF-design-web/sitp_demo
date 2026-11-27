package com.example.sitp.course;

import com.example.sitp.access.repository.RedeemableCodeRepository;
import com.example.sitp.access.repository.SessionRepository;
import com.example.sitp.course.model.Audience;
import com.example.sitp.course.model.Category;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.CategoryRepository;
import com.example.sitp.course.repository.ChapterRepository;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.course.repository.CourseReviewLogRepository;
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

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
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
class PublicFaceMockMvcTest {

    private static final String FORM = "application/x-www-form-urlencoded";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ChapterRepository chapterRepository;

    @Autowired
    private CourseReviewLogRepository reviewLogRepository;

    @Autowired
    private RedeemableCodeRepository redeemableCodeRepository;

    @Autowired
    private PaymentProofRepository paymentProofRepository;

    @Autowired
    private SessionRepository sessionRepository;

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
        categoryRepository.deleteAll();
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

    private Category seedCategory(String name, String nameFr, String slug) {
        return categoryRepository.save(Category.builder()
                .name(name)
                .nameFr(nameFr)
                .slug(slug)
                .build());
    }

    private Course seedCourse(User trainer, Category category, String title,
                              CourseStatus status, Audience audience) {
        return courseRepository.save(Course.builder()
                .title(title)
                .description("About " + title)
                .thumbnailUrl("https://cdn.test/" + title.replace(' ', '-') + ".jpg")
                .labels("tag")
                .targetAudience(audience)
                .price(new BigDecimal("49.90"))
                .trainer(trainer)
                .category(category)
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
    void categories_arePublic_andCountOnlyPublishedCourses() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        Category development = seedCategory("Development", "Développement", "development");
        Category business = seedCategory("Business", "Affaires", "business");
        seedCourse(trainer, development, "Published Git", CourseStatus.APPROVED, Audience.OUTSIDER);
        seedCourse(trainer, development, "Second Git", CourseStatus.APPROVED, Audience.INTERN);
        seedCourse(trainer, development, "Draft Git", CourseStatus.PENDING, Audience.OUTSIDER);
        seedCourse(trainer, business, "Published Freight", CourseStatus.APPROVED, Audience.OUTSIDER);

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.slug == 'development')].courseCount", hasItem(2)))
                .andExpect(jsonPath("$[?(@.slug == 'development')].nameFr", hasItem("Développement")))
                .andExpect(jsonPath("$[?(@.slug == 'business')].courseCount", hasItem(1)));

        mockMvc.perform(get("/api/categories/development"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Development"))
                .andExpect(jsonPath("$.courseCount").value(2));

        mockMvc.perform(get("/api/categories/unknown-field"))
                .andExpect(status().isNotFound());
    }

    @Test
    void bossCreatesCategory_slugDerivedFromName() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS);
        jakarta.servlet.http.Cookie boss = loginAndGrabCookie("boss@mail.com");

        mockMvc.perform(post("/api/admin/categories")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("name", "  Data Science  ")
                        .param("nameFr", "Science des données"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Data Science"))
                .andExpect(jsonPath("$.slug").value("data-science"))
                .andExpect(jsonPath("$.nameFr").value("Science des données"))
                .andExpect(jsonPath("$.courseCount").value(0));

        mockMvc.perform(post("/api/admin/categories")
                        .cookie(boss)
                        .contentType(FORM)
                        .param("name", "Data Science"))
                .andExpect(status().isConflict());
    }

    @Test
    void categoryManagement_isBossOnly() throws Exception {
        cleanTables();
        seedUser("trainer", Role.TRAINER);
        seedUser("assistant", Role.ADMIN_ASSISTANT);
        jakarta.servlet.http.Cookie trainer = loginAndGrabCookie("trainer@mail.com");
        jakarta.servlet.http.Cookie assistant = loginAndGrabCookie("assistant@mail.com");

        mockMvc.perform(post("/api/admin/categories")
                        .contentType(FORM)
                        .param("name", "Anonymous Field"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/admin/categories")
                        .cookie(trainer)
                        .contentType(FORM)
                        .param("name", "Trainer Field"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/admin/categories")
                        .cookie(assistant)
                        .contentType(FORM)
                        .param("name", "Assistant Field"))
                .andExpect(status().isForbidden());
    }

    @Test
    void rename_keepsTheStableSlug() throws Exception {
        cleanTables();
        seedUser("boss", Role.BOSS);
        Category category = seedCategory("Logistics", null, "logistics");
        jakarta.servlet.http.Cookie boss = loginAndGrabCookie("boss@mail.com");

        mockMvc.perform(put("/api/admin/categories/" + category.getId())
                        .cookie(boss)
                        .contentType(FORM)
                        .param("name", "Trade & Logistics")
                        .param("nameFr", "Commerce et logistique"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Trade & Logistics"))
                .andExpect(jsonPath("$.slug").value("logistics"));

        mockMvc.perform(get("/api/categories/logistics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Trade & Logistics"));
    }

    @Test
    void delete_refusesWhileCoursesSitInside_thenDeletesWhenEmpty() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        seedUser("boss", Role.BOSS);
        Category category = seedCategory("Design", null, "design");
        Course course = seedCourse(trainer, category, "Figma Basics", CourseStatus.APPROVED, Audience.OUTSIDER);
        jakarta.servlet.http.Cookie boss = loginAndGrabCookie("boss@mail.com");

        mockMvc.perform(delete("/api/admin/categories/" + category.getId()).cookie(boss))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/admin/categories/courses/" + course.getId()).cookie(boss))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").doesNotExist());

        mockMvc.perform(delete("/api/admin/categories/" + category.getId()).cookie(boss))
                .andExpect(status().isNoContent());
    }

    @Test
    void bossAssignsCourseCategory_andTheCatalogShowsIt() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        seedUser("boss", Role.BOSS);
        Category category = seedCategory("IT & Software", "Informatique", "it");
        Course course = seedCourse(trainer, null, "Git Foundations", CourseStatus.APPROVED, Audience.OUTSIDER);
        jakarta.servlet.http.Cookie boss = loginAndGrabCookie("boss@mail.com");

        mockMvc.perform(post("/api/admin/categories/courses/" + course.getId())
                        .cookie(boss)
                        .contentType(FORM)
                        .param("categoryId", String.valueOf(category.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category.slug").value("it"))
                .andExpect(jsonPath("$.category.name").value("IT & Software"));

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category.slug").value("it"));

        mockMvc.perform(get("/api/categories/it"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courseCount").value(1));
    }

    @Test
    void trainerCreate_carriesTheCategoryId_andRefusesAnUnknownOne() throws Exception {
        cleanTables();
        seedUser("trainer", Role.TRAINER);
        Category category = seedCategory("Marketing", "Marketing", "marketing");
        jakarta.servlet.http.Cookie trainer = loginAndGrabCookie("trainer@mail.com");

        mockMvc.perform(post("/api/courses/trainer")
                        .cookie(trainer)
                        .contentType(FORM)
                        .param("title", "Field Marketing")
                        .param("targetAudience", "OUTSIDER")
                        .param("price", "39.90")
                        .param("categoryId", String.valueOf(category.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category.slug").value("marketing"))
                .andExpect(jsonPath("$.status").value("PENDING"));

        mockMvc.perform(post("/api/courses/trainer")
                        .cookie(trainer)
                        .contentType(FORM)
                        .param("title", "Ghost Field")
                        .param("targetAudience", "OUTSIDER")
                        .param("categoryId", "99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void publicStats_countPublishedCourses_andDistinctInstructors() throws Exception {
        cleanTables();
        User first = seedUser("trainerone", Role.TRAINER);
        User second = seedUser("trainertwo", Role.TRAINER);
        seedCourse(first, null, "First A", CourseStatus.APPROVED, Audience.OUTSIDER);
        seedCourse(first, null, "First B", CourseStatus.APPROVED, Audience.INTERN);
        seedCourse(first, null, "First Draft", CourseStatus.PENDING, Audience.OUTSIDER);
        seedCourse(second, null, "Second A", CourseStatus.APPROVED, Audience.OUTSIDER);

        mockMvc.perform(get("/api/public/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publishedCourses").value(3))
                .andExpect(jsonPath("$.instructors").value(2));
    }

    @Test
    void catalogCarriesTheTrainer_soGuestsCanOpenTheProfile() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        trainer.setFirstName("Awa");
        trainer.setLastName("Nkemayang");
        trainer = userRepository.save(trainer);
        Course withTrainer = seedCourse(trainer, null, "With Trainer", CourseStatus.APPROVED, Audience.OUTSIDER);
        Course orphan = courseRepository.save(Course.builder()
                .title("Legacy Orphan")
                .targetAudience(Audience.OUTSIDER)
                .status(CourseStatus.APPROVED)
                .build());

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + withTrainer.getId() + ")].trainerName",
                        hasItem("Awa Nkemayang")))
                .andExpect(jsonPath("$[?(@.id == " + withTrainer.getId() + ")].trainerId",
                        hasItem(trainer.getId().intValue())))
                .andExpect(jsonPath("$[?(@.id == " + orphan.getId() + ")].trainerId", hasSize(0)));
    }

    @Test
    void publicTrainerProfile_showsPublishedCoursesOnly_andNeverTheEmail() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        trainer.setFirstName("Awa");
        trainer.setLastName("Nkemayang");
        trainer.setBio("Port logistics and customs, taught in the field.");
        trainer = userRepository.save(trainer);
        User learner = seedUser("learner", Role.TRAINEE);
        seedCourse(trainer, null, "Published Freight", CourseStatus.APPROVED, Audience.OUTSIDER);
        seedCourse(trainer, null, "Hidden Freight", CourseStatus.PENDING, Audience.OUTSIDER);

        mockMvc.perform(get("/api/trainers/" + trainer.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Awa"))
                .andExpect(jsonPath("$.lastName").value("Nkemayang"))
                .andExpect(jsonPath("$.bio").value("Port logistics and customs, taught in the field."))
                .andExpect(jsonPath("$.courses", hasSize(1)))
                .andExpect(jsonPath("$.courses[0].title").value("Published Freight"))
                .andExpect(jsonPath("$.email").doesNotExist());

        mockMvc.perform(get("/api/trainers/99999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/trainers/" + learner.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void trainerBio_roundTripsFromTheProfileEdit() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        jakarta.servlet.http.Cookie cookie = loginAndGrabCookie("trainer@mail.com");

        mockMvc.perform(post("/api/users/me")
                        .cookie(cookie)
                        .contentType(FORM)
                        .param("username", "trainer")
                        .param("bio", "  Ten years on the Douala port.  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Ten years on the Douala port."));

        mockMvc.perform(get("/api/trainers/" + trainer.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Ten years on the Douala port."));
    }
}
