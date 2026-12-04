package com.example.sitp.payout;

import com.example.sitp.access.repository.SessionRepository;
import com.example.sitp.activity.model.ActivityAction;
import com.example.sitp.activity.repository.ActivityLogRepository;
import com.example.sitp.course.model.Audience;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.CourseRepository;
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
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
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
class TrainerPayoutMockMvcTest {

    private static final String FORM = "application/x-www-form-urlencoded";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PaymentProofRepository paymentProofRepository;

    @Autowired
    private SessionRepository sessionRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ActivityLogRepository activityLogRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private void cleanTables() {
        activityLogRepository.deleteAll();
        paymentProofRepository.deleteAll();
        sessionRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();
    }

    private User seedUser(String username, Role role, String firstName, String lastName,
                          String sharePercent) {
        return userRepository.save(User.builder()
                .email(username + "@mail.com")
                .username(username)
                .passwordHash(passwordEncoder.encode("password123"))
                .role(role)
                .accountType(AccountType.OUTSIDER)
                .firstName(firstName)
                .lastName(lastName)
                .enabled(true)
                .revenueSharePercent(sharePercent == null
                        ? null : new BigDecimal(sharePercent))
                .build());
    }

    private Course course(String title, User trainer) {
        return courseRepository.save(Course.builder()
                .title(title)
                .description("A course for payout checks")
                .targetAudience(Audience.OUTSIDER)
                .price(new BigDecimal("100.00"))
                .trainer(trainer)
                .status(CourseStatus.APPROVED)
                .build());
    }

    private PaymentProof proof(User buyer, Course course, String amount,
                               PaymentProofStatus status, LocalDateTime decidedAt) {
        return paymentProofRepository.save(PaymentProof.builder()
                .uploader(buyer)
                .course(course)
                .fileUrl("receipts/seeded.png")
                .amount(new BigDecimal(amount))
                .paymentMethod("MTN Mobile Money")
                .status(status)
                .decidedAt(decidedAt)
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
    void trainerReadsOnlyApprovedPaymentsForOwnCourses() throws Exception {
        cleanTables();
        User firstTrainer = seedUser("trainer.one", Role.TRAINER,
                "Trainer", "One", "70.00");
        User secondTrainer = seedUser("trainer.two", Role.TRAINER,
                "Trainer", "Two", "50.00");
        User firstBuyer = seedUser("buyer.one", Role.TRAINEE,
                "Buyer", "One", null);
        User secondBuyer = seedUser("buyer.two", Role.TRAINEE,
                "Buyer", "Two", null);

        Course alpha = course("Alpha", firstTrainer);
        Course beta = course("Beta", firstTrainer);
        Course other = course("Other", secondTrainer);

        proof(firstBuyer, alpha, "100.00", PaymentProofStatus.APPROVED, LocalDateTime.now());
        proof(secondBuyer, beta, "50.00", PaymentProofStatus.APPROVED, LocalDateTime.now());
        proof(firstBuyer, alpha, "30.00", PaymentProofStatus.PENDING, null);
        proof(secondBuyer, beta, "40.00", PaymentProofStatus.REJECTED, LocalDateTime.now());
        proof(firstBuyer, other, "200.00", PaymentProofStatus.APPROVED, LocalDateTime.now());

        jakarta.servlet.http.Cookie cookie = login("trainer.one@mail.com");

        mockMvc.perform(get("/api/trainer/payouts").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trainerId").value(firstTrainer.getId()))
                .andExpect(jsonPath("$.sharePercent").value(70.0))
                .andExpect(jsonPath("$.courses").value(2))
                .andExpect(jsonPath("$.sales").value(2))
                .andExpect(jsonPath("$.grossAmount").value(150.0))
                .andExpect(jsonPath("$.trainerAmount").value(105.0))
                .andExpect(jsonPath("$.platformAmount").value(45.0))
                .andExpect(jsonPath("$.rows", hasSize(2)))
                .andExpect(jsonPath("$.rows[0].courseTitle").value("Alpha"))
                .andExpect(jsonPath("$.rows[0].sales").value(1))
                .andExpect(jsonPath("$.rows[0].grossAmount").value(100.0))
                .andExpect(jsonPath("$.rows[0].trainerAmount").value(70.0))
                .andExpect(jsonPath("$.rows[1].courseTitle").value("Beta"))
                .andExpect(jsonPath("$.rows[1].trainerAmount").value(35.0));
    }

    @Test
    void bossSetsTheShare_andTheTrainerSeesItImmediately() throws Exception {
        cleanTables();
        User boss = seedUser("boss.one", Role.BOSS, "Boss", "One", null);
        User trainer = seedUser("trainer.one", Role.TRAINER,
                "Trainer", "One", null);
        User buyer = seedUser("buyer.one", Role.TRAINEE,
                "Buyer", "One", null);
        Course course = course("Alpha", trainer);
        proof(buyer, course, "100.00", PaymentProofStatus.APPROVED, LocalDateTime.now());

        jakarta.servlet.http.Cookie bossCookie = login("boss.one@mail.com");

        mockMvc.perform(get("/api/admin/trainer-payouts").cookie(bossCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].trainerId").value(trainer.getId()))
                .andExpect(jsonPath("$[0].sharePercent").doesNotExist())
                .andExpect(jsonPath("$[0].grossAmount").value(100.0))
                .andExpect(jsonPath("$[0].trainerAmount").doesNotExist());

        mockMvc.perform(put("/api/admin/trainer-payouts/" + trainer.getId())
                        .cookie(bossCookie)
                        .contentType(FORM)
                        .param("percent", "80"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sharePercent").value(80.0))
                .andExpect(jsonPath("$.trainerAmount").value(80.0))
                .andExpect(jsonPath("$.platformAmount").value(20.0));

        assertThat(activityLogRepository.findAll())
                .anyMatch(log -> log.getAction().equals(
                        ActivityAction.TRAINER_PAYOUT_UPDATED.name()));

        jakarta.servlet.http.Cookie trainerCookie = login("trainer.one@mail.com");
        mockMvc.perform(get("/api/trainer/payouts").cookie(trainerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sharePercent").value(80.0))
                .andExpect(jsonPath("$.trainerAmount").value(80.0))
                .andExpect(jsonPath("$.platformAmount").value(20.0));
    }

    @Test
    void unsetShareStillShowsGrossButNoCalculatedEarnings() throws Exception {
        cleanTables();
        seedUser("trainer.one", Role.TRAINER, "Trainer", "One", null);
        User buyer = seedUser("buyer.one", Role.TRAINEE, "Buyer", "One", null);
        User trainer = userRepository.findByUsername("trainer.one").orElseThrow();
        Course course = course("Alpha", trainer);
        proof(buyer, course, "100.00", PaymentProofStatus.APPROVED, LocalDateTime.now());

        jakarta.servlet.http.Cookie cookie = login("trainer.one@mail.com");

        mockMvc.perform(get("/api/trainer/payouts").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sharePercent").doesNotExist())
                .andExpect(jsonPath("$.grossAmount").value(100.0))
                .andExpect(jsonPath("$.trainerAmount").doesNotExist())
                .andExpect(jsonPath("$.platformAmount").doesNotExist())
                .andExpect(jsonPath("$.rows[0].trainerAmount").doesNotExist());
    }

    @Test
    void onlyTheBossCanReadOrChangeThePayoutSetting() throws Exception {
        cleanTables();
        seedUser("boss.one", Role.BOSS, "Boss", "One", null);
        User trainer = seedUser("trainer.one", Role.TRAINER,
                "Trainer", "One", "60.00");
        seedUser("assistant.one", Role.ADMIN_ASSISTANT,
                "Assistant", "One", null);
        seedUser("learner.one", Role.TRAINEE, "Learner", "One", null);

        mockMvc.perform(get("/api/admin/trainer-payouts"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/trainer/payouts"))
                .andExpect(status().isUnauthorized());

        jakarta.servlet.http.Cookie assistantCookie = login("assistant.one@mail.com");
        mockMvc.perform(get("/api/admin/trainer-payouts").cookie(assistantCookie))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/admin/trainer-payouts/" + trainer.getId())
                        .cookie(assistantCookie)
                        .contentType(FORM)
                        .param("percent", "75"))
                .andExpect(status().isForbidden());

        jakarta.servlet.http.Cookie trainerCookie = login("trainer.one@mail.com");
        mockMvc.perform(get("/api/admin/trainer-payouts").cookie(trainerCookie))
                .andExpect(status().isForbidden());

        jakarta.servlet.http.Cookie learnerCookie = login("learner.one@mail.com");
        mockMvc.perform(get("/api/trainer/payouts").cookie(learnerCookie))
                .andExpect(status().isForbidden());
    }

    @Test
    void shareOutsideZeroToHundred_andNonTrainerTargets_areRejected() throws Exception {
        cleanTables();
        seedUser("boss.one", Role.BOSS, "Boss", "One", null);
        User trainer = seedUser("trainer.one", Role.TRAINER,
                "Trainer", "One", null);
        User learner = seedUser("learner.one", Role.TRAINEE,
                "Learner", "One", null);

        jakarta.servlet.http.Cookie bossCookie = login("boss.one@mail.com");

        mockMvc.perform(put("/api/admin/trainer-payouts/" + trainer.getId())
                        .cookie(bossCookie)
                        .contentType(FORM)
                        .param("percent", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "percent: Share percent must be between 0 and 100."));

        mockMvc.perform(put("/api/admin/trainer-payouts/" + trainer.getId())
                        .cookie(bossCookie)
                        .contentType(FORM)
                        .param("percent", "101"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/admin/trainer-payouts/" + learner.getId())
                        .cookie(bossCookie)
                        .contentType(FORM)
                        .param("percent", "50"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Trainer not found."));
    }

    @Test
    void theAdminListIncludesEveryTrainer_evenWithoutSales() throws Exception {
        cleanTables();
        seedUser("boss.one", Role.BOSS, "Boss", "One", null);
        User trainerOne = seedUser("trainer.one", Role.TRAINER,
                "Trainer", "One", "70.00");
        seedUser("trainer.two", Role.TRAINER, "Trainer", "Two", null);
        seedUser("buyer.one", Role.TRAINEE, "Buyer", "One", null);
        User buyer = userRepository.findByUsername("buyer.one").orElseThrow();
        Course course = course("Alpha", trainerOne);
        proof(buyer, course, "100.00", PaymentProofStatus.APPROVED, LocalDateTime.now());

        jakarta.servlet.http.Cookie bossCookie = login("boss.one@mail.com");

        mockMvc.perform(get("/api/admin/trainer-payouts").cookie(bossCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].trainerName",
                        containsInAnyOrder("Trainer One", "Trainer Two")))
                .andExpect(jsonPath("$[0].grossAmount").value(100.0))
                .andExpect(jsonPath("$[0].trainerAmount").value(70.0))
                .andExpect(jsonPath("$[1].grossAmount").value(0.0))
                .andExpect(jsonPath("$[1].sharePercent").doesNotExist());
    }
}
