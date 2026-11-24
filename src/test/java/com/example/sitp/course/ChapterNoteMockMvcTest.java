package com.example.sitp.course;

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
import com.example.sitp.user.model.AccountType;
import com.example.sitp.user.model.Role;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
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

import static org.hamcrest.Matchers.containsString;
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
class ChapterNoteMockMvcTest {

    private static final String FORM = "application/x-www-form-urlencoded";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ChapterNoteRepository noteRepository;

    @Autowired
    private ChapterRepository chapterRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private RedeemableCodeRepository redeemableCodeRepository;

    @Autowired
    private SessionRepository sessionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private void cleanTables() {
        noteRepository.deleteAll();
        redeemableCodeRepository.deleteAll();
        sessionRepository.deleteAll();
        chapterRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();
    }

    @AfterEach
    void leaveTheBuildingAsWeFoundIt() {
        cleanTables();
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

    private Course seedCourse(User trainer) {
        return courseRepository.save(Course.builder()
                .title("Noted Course")
                .description("A course with room for notes")
                .targetAudience(Audience.OUTSIDER)
                .price(new BigDecimal("49.90"))
                .trainer(trainer)
                .status(CourseStatus.APPROVED)
                .build());
    }

    private Chapter seedChapter(Course course) {
        return chapterRepository.save(Chapter.builder()
                .title("First steps")
                .videoUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
                .position(1)
                .course(course)
                .build());
    }

    private void grantAccess(User learner, Course course) {
        redeemableCodeRepository.save(RedeemableCode.builder()
                .code("NOTE-" + learner.getId() + "-" + course.getId())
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
    void anonymousList_earnsTheBuildingsLock_401() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        Course course = seedCourse(trainer);
        Chapter chapter = seedChapter(course);

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/notes"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void learnerWithoutAccess_earnsTheHonest403() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        seedUser("outsider", Role.TRAINEE);
        Course course = seedCourse(trainer);
        Chapter chapter = seedChapter(course);
        jakarta.servlet.http.Cookie cookie = loginAndGrabCookie("outsider@mail.com");

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/notes").cookie(cookie))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied."));
    }

    @Test
    void learnerWithAccess_savesListsEditsAndDeletesTheirNote() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer);
        Chapter chapter = seedChapter(course);
        grantAccess(learner, course);
        jakarta.servlet.http.Cookie cookie = loginAndGrabCookie("learner@mail.com");

        String created = mockMvc.perform(post("/api/chapters/" + chapter.getId() + "/notes")
                        .contentType(FORM)
                        .param("body", "Branches are just labels.")
                        .param("timestampSeconds", "42")
                        .cookie(cookie))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.chapterId").value(chapter.getId()))
                .andExpect(jsonPath("$.body").value("Branches are just labels."))
                .andExpect(jsonPath("$.timestampSeconds").value(42))
                .andReturn()
                .getResponse()
                .getContentAsString();

        long noteId = Long.parseLong(created.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/notes").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].body").value("Branches are just labels."));

        mockMvc.perform(put("/api/notes/" + noteId)
                        .contentType(FORM)
                        .param("body", "Branches are cheap; merges are the work.")
                        .param("timestampSeconds", "90")
                        .cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body").value("Branches are cheap; merges are the work."))
                .andExpect(jsonPath("$.timestampSeconds").value(90));

        mockMvc.perform(delete("/api/notes/" + noteId).cookie(cookie))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/notes").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void blankNote_earnsTheHonest400() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer);
        Chapter chapter = seedChapter(course);
        grantAccess(learner, course);
        jakarta.servlet.http.Cookie cookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(post("/api/chapters/" + chapter.getId() + "/notes")
                        .contentType(FORM)
                        .param("body", "   ")
                        .cookie(cookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Note text is required.")));
    }

    @Test
    void notesOnAnUnknownEpisode_earnTheThrown404() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        Course course = seedCourse(trainer);
        seedChapter(course);
        grantAccess(learner, course);
        jakarta.servlet.http.Cookie cookie = loginAndGrabCookie("learner@mail.com");

        mockMvc.perform(get("/api/chapters/9999/notes").cookie(cookie))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Episode not found."));
    }

    @Test
    void anotherLearnerCannotEditOrDeleteYourNote_404() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User owner = seedUser("owner", Role.TRAINEE);
        User other = seedUser("other", Role.TRAINEE);
        Course course = seedCourse(trainer);
        Chapter chapter = seedChapter(course);
        grantAccess(owner, course);
        grantAccess(other, course);
        jakarta.servlet.http.Cookie ownerCookie = loginAndGrabCookie("owner@mail.com");
        jakarta.servlet.http.Cookie otherCookie = loginAndGrabCookie("other@mail.com");

        String created = mockMvc.perform(post("/api/chapters/" + chapter.getId() + "/notes")
                        .contentType(FORM)
                        .param("body", "Mine alone.")
                        .cookie(ownerCookie))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        long noteId = Long.parseLong(created.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mockMvc.perform(put("/api/notes/" + noteId)
                        .contentType(FORM)
                        .param("body", "Hijacked.")
                        .cookie(otherCookie))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Note not found."));

        mockMvc.perform(delete("/api/notes/" + noteId).cookie(otherCookie))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Note not found."));

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/notes").cookie(ownerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].body").value("Mine alone."));
    }

    @Test
    void bossReadsAnyCourse_butOnlySeesTheirOwnNotes() throws Exception {
        cleanTables();
        User trainer = seedUser("trainer", Role.TRAINER);
        User learner = seedUser("learner", Role.TRAINEE);
        seedUser("boss", Role.BOSS);
        Course course = seedCourse(trainer);
        Chapter chapter = seedChapter(course);
        grantAccess(learner, course);
        jakarta.servlet.http.Cookie learnerCookie = loginAndGrabCookie("learner@mail.com");
        jakarta.servlet.http.Cookie bossCookie = loginAndGrabCookie("boss@mail.com");

        mockMvc.perform(post("/api/chapters/" + chapter.getId() + "/notes")
                        .contentType(FORM)
                        .param("body", "Learner's private note.")
                        .cookie(learnerCookie))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/chapters/" + chapter.getId() + "/notes").cookie(bossCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}
