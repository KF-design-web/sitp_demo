package com.example.sitp.verification;

import com.example.sitp.access.repository.SessionRepository;
import com.example.sitp.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class VerificationFlowMockMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SessionRepository sessionRepository;


    @Autowired
    private VerificationCodeRepository verificationCodeRepository;

    @org.springframework.test.context.bean.override.mockito.MockitoBean
    private EmailSender emailSender;

    private final java.util.Deque<String> sentBodies = new java.util.concurrent.ConcurrentLinkedDeque<>();

    private void cleanTables() {
        sessionRepository.deleteAll();
        userRepository.deleteAll();
        verificationCodeRepository.deleteAll();
        sentBodies.clear();
    }

    private void registerBob() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType("application/x-www-form-urlencoded")
                        .param("email", "bob@mail.com")
                        .param("username", "bob")
                        .param("firstName", "Bob")
                        .param("lastName", "Example")
                        .param("password", "password123")
                        .param("passwordConfirm", "password123")
                        .param("captchaToken", "test-token"))
                .andExpect(status().isCreated());
    }

    private String lastCode() {
        String body = sentBodies.getLast();
        var m = java.util.regex.Pattern.compile("code is: (\\d{6})").matcher(body);
        return m.find() ? m.group(1) : "";
    }

    private void mockitoSend(String to, String subject, String body) {
        sentBodies.addLast(body);
    }

    @Test
    void register_thenVerifyEmail_opensTheAccount() throws Exception {
        cleanTables();

        org.mockito.Mockito.doAnswer(inv -> {
            mockitoSend(inv.getArgument(0), inv.getArgument(1), inv.getArgument(2));
            return null;
        }).when(emailSender).send(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString());

        registerBob();
        mockMvc.perform(post("/api/auth/login")
                        .contentType("application/x-www-form-urlencoded")
                        .param("email", "bob@mail.com")
                        .param("password", "password123")
                        .param("captchaToken", "test-token"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/verification/verify-email")
                        .contentType("application/x-www-form-urlencoded")
                        .param("username", "bob")
                        .param("code", "000001"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid or expired code."))
                .andExpect(header().doesNotExist("Set-Cookie"));

        String verifiedCookie = mockMvc.perform(post("/api/verification/verify-email")
                        .contentType("application/x-www-form-urlencoded")
                        .param("username", "bob")
                        .param("code", lastCode()))
                .andExpect(status().isNoContent())
                .andExpect(header().exists("Set-Cookie"))
                .andReturn().getResponse().getHeader("Set-Cookie");

        mockMvc.perform(get("/api/auth/me")
                        .cookie(new jakarta.servlet.http.Cookie("sitp_session",
                                verifiedCookie.split(";", 2)[0].split("=", 2)[1])))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("bob"));
        mockMvc.perform(post("/api/auth/login")
                        .contentType("application/x-www-form-urlencoded")
                        .param("email", "bob@mail.com")
                        .param("password", "password123")
                        .param("captchaToken", "test-token"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/verification/verify-email")
                        .contentType("application/x-www-form-urlencoded")
                        .param("username", "bob")
                        .param("code", lastCode()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void wrongCode_leavesNoSession() throws Exception {
        cleanTables();

        org.mockito.Mockito.doAnswer(inv -> {
            mockitoSend(inv.getArgument(0), inv.getArgument(1), inv.getArgument(2));
            return null;
        }).when(emailSender).send(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString());

        registerBob();

        mockMvc.perform(post("/api/verification/verify-email")
                        .contentType("application/x-www-form-urlencoded")
                        .param("username", "bob")
                        .param("code", "000001"))
                .andExpect(status().isBadRequest())
                .andExpect(header().doesNotExist("Set-Cookie"));

        org.assertj.core.api.Assertions.assertThat(sessionRepository.count()).isZero();
    }

    @Test
    void forgotPassword_thenResetPassword_changesTheHash_andKillsSessions() throws Exception {
        cleanTables();

        org.mockito.Mockito.doAnswer(inv -> {
            mockitoSend(inv.getArgument(0), inv.getArgument(1), inv.getArgument(2));
            return null;
        }).when(emailSender).send(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString());

        registerBob();
        mockMvc.perform(post("/api/verification/verify-email")
                        .contentType("application/x-www-form-urlencoded")
                        .param("username", "bob")
                        .param("code", lastCode()))
                .andExpect(status().isNoContent());
        String cookie = mockMvc.perform(post("/api/auth/login")
                        .contentType("application/x-www-form-urlencoded")
                        .param("email", "bob@mail.com")
                        .param("password", "password123")
                        .param("captchaToken", "test-token"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getHeader("Set-Cookie");
        String oldToken = cookie.split(";", 2)[0].split("=", 2)[1];

        String oldHash = userRepository.findByUsername("bob").orElseThrow().getPasswordHash();

        mockMvc.perform(post("/api/verification/forgot-password")
                        .contentType("application/x-www-form-urlencoded")
                        .param("email", "bob@mail.com"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/verification/forgot-password")
                        .contentType("application/x-www-form-urlencoded")
                        .param("email", "ghost@mail.com"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/verification/reset-password")
                        .contentType("application/x-www-form-urlencoded")
                        .param("username", "bob")
                        .param("code", lastCode())
                        .param("newPassword", "newpass456")
                        .param("newPasswordConfirm", "newpass456"))
                .andExpect(status().isNoContent());

        String newHash = userRepository.findByUsername("bob").orElseThrow().getPasswordHash();
        org.assertj.core.api.Assertions.assertThat(newHash).isNotEqualTo(oldHash);
        mockMvc.perform(post("/api/auth/login")
                        .contentType("application/x-www-form-urlencoded")
                        .param("email", "bob@mail.com")
                        .param("password", "newpass456")
                        .param("captchaToken", "test-token"))
                .andExpect(status().isOk());

        org.assertj.core.api.Assertions.assertThat(
                sessionRepository.findByTokenAndActiveTrue(oldToken)).isEmpty();
    }

    @Test
    void resetPassword_disagreeingConfirmation_rejected() throws Exception {
        cleanTables();

        org.mockito.Mockito.doAnswer(inv -> {
            mockitoSend(inv.getArgument(0), inv.getArgument(1), inv.getArgument(2));
            return null;
        }).when(emailSender).send(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString());

        registerBob();
        mockMvc.perform(post("/api/verification/verify-email")
                        .contentType("application/x-www-form-urlencoded")
                        .param("username", "bob")
                        .param("code", lastCode()))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/verification/forgot-password")
                        .contentType("application/x-www-form-urlencoded")
                        .param("email", "bob@mail.com"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/verification/reset-password")
                        .contentType("application/x-www-form-urlencoded")
                        .param("username", "bob")
                        .param("code", lastCode())
                        .param("newPassword", "newpass456")
                        .param("newPasswordConfirm", "different789"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Passwords do not match."));
    }

    @Test
    void expiredVerificationCode_rejected() throws Exception {
        cleanTables();

        org.mockito.Mockito.doAnswer(inv -> {
            mockitoSend(inv.getArgument(0), inv.getArgument(1), inv.getArgument(2));
            return null;
        }).when(emailSender).send(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString());

        registerBob();

        var row = verificationCodeRepository
                .findFirstByUsernameIgnoreCaseAndPurposeAndUsedFalseOrderByCreatedAtDesc(
                        "bob", VerificationPurpose.VERIFY_EMAIL)
                .orElseThrow();
        row.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        verificationCodeRepository.save(row);

        mockMvc.perform(post("/api/verification/verify-email")
                        .contentType("application/x-www-form-urlencoded")
                        .param("username", "bob")
                        .param("code", "123456"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid or expired code."));
    }

    @Test
    void resend_immediatelyAfterRegistering_isRateLimited() throws Exception {
        cleanTables();
        registerBob();

        mockMvc.perform(post("/api/verification/resend-verification")
                        .contentType("application/x-www-form-urlencoded")
                        .param("username", "bob"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.message")
                        .value("A code was just sent. Please wait a minute before asking for another."));
    }

    @Test
    void resend_afterTheCooldown_mailsAFreshCodeThatOpensTheAccount() throws Exception {
        cleanTables();

        org.mockito.Mockito.doAnswer(inv -> {
            mockitoSend(inv.getArgument(0), inv.getArgument(1), inv.getArgument(2));
            return null;
        }).when(emailSender).send(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString());

        registerBob();
        verificationCodeRepository.deleteAll();

        int before = sentBodies.size();
        mockMvc.perform(post("/api/verification/resend-verification")
                        .contentType("application/x-www-form-urlencoded")
                        .param("username", "bob"))
                .andExpect(status().isNoContent());
        org.assertj.core.api.Assertions.assertThat(sentBodies).hasSize(before + 1);

        mockMvc.perform(post("/api/verification/verify-email")
                        .contentType("application/x-www-form-urlencoded")
                        .param("username", "bob")
                        .param("code", lastCode()))
                .andExpect(status().isNoContent());

        org.assertj.core.api.Assertions.assertThat(
                userRepository.findByUsername("bob").orElseThrow().isEnabled()).isTrue();
    }

    @Test
    void resend_unknownUsername_isNotFound() throws Exception {
        cleanTables();

        mockMvc.perform(post("/api/verification/resend-verification")
                        .contentType("application/x-www-form-urlencoded")
                        .param("username", "ghost"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("No unverified account matches that username."));
    }

    @Test
    void resend_alreadyVerifiedAccount_isNotFound() throws Exception {
        cleanTables();

        org.mockito.Mockito.doAnswer(inv -> {
            mockitoSend(inv.getArgument(0), inv.getArgument(1), inv.getArgument(2));
            return null;
        }).when(emailSender).send(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString());

        registerBob();
        mockMvc.perform(post("/api/verification/verify-email")
                        .contentType("application/x-www-form-urlencoded")
                        .param("username", "bob")
                        .param("code", lastCode()))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/verification/resend-verification")
                        .contentType("application/x-www-form-urlencoded")
                        .param("username", "bob"))
                .andExpect(status().isNotFound());
    }

    @Test
    void register_whenTheMailFails_keepsTheAccountAndLetsTheUserResendAtOnce() throws Exception {
        cleanTables();

        org.mockito.Mockito.doThrow(new org.springframework.mail.MailSendException("smtp down"))
                .doAnswer(inv -> {
                    mockitoSend(inv.getArgument(0), inv.getArgument(1), inv.getArgument(2));
                    return null;
                })
                .when(emailSender).send(org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.anyString());

        registerBob();

        var bob = userRepository.findByUsername("bob").orElseThrow();
        org.assertj.core.api.Assertions.assertThat(bob.isEnabled()).isFalse();

        mockMvc.perform(post("/api/verification/resend-verification")
                        .contentType("application/x-www-form-urlencoded")
                        .param("username", "bob"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/verification/verify-email")
                        .contentType("application/x-www-form-urlencoded")
                        .param("username", "bob")
                        .param("code", lastCode()))
                .andExpect(status().isNoContent());

        org.assertj.core.api.Assertions.assertThat(
                userRepository.findByUsername("bob").orElseThrow().isEnabled()).isTrue();
    }

    @Test
    void resend_whenTheRelayFails_saysSoInsteadOfPretending() throws Exception {
        cleanTables();
        registerBob();
        verificationCodeRepository.deleteAll();

        org.mockito.Mockito.doThrow(new org.springframework.mail.MailSendException("smtp down"))
                .when(emailSender).send(org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.anyString());

        mockMvc.perform(post("/api/verification/resend-verification")
                        .contentType("application/x-www-form-urlencoded")
                        .param("username", "bob"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message")
                        .value("The verification email could not be sent. Please try again in a moment."));
    }

    @Test
    void register_tellsThePageWhetherTheVerificationMailLeft() throws Exception {
        cleanTables();

        org.mockito.Mockito.doThrow(new org.springframework.mail.MailSendException("smtp down"))
                .when(emailSender).send(org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.anyString());
        mockMvc.perform(post("/api/auth/register")
                        .contentType("application/x-www-form-urlencoded")
                        .param("email", "down@mail.com")
                        .param("username", "down")
                        .param("firstName", "Down")
                        .param("lastName", "Relay")
                        .param("password", "password123")
                        .param("passwordConfirm", "password123")
                        .param("captchaToken", "test-token"))
                .andExpect(status().isCreated())
                .andExpect(header().string("X-Verification-Mail", "failed"));

        org.mockito.Mockito.doAnswer(inv -> {
            mockitoSend(inv.getArgument(0), inv.getArgument(1), inv.getArgument(2));
            return null;
        }).when(emailSender).send(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString());
        mockMvc.perform(post("/api/auth/register")
                        .contentType("application/x-www-form-urlencoded")
                        .param("email", "up@mail.com")
                        .param("username", "upmail")
                        .param("firstName", "Up")
                        .param("lastName", "Relay")
                        .param("password", "password123")
                        .param("passwordConfirm", "password123")
                        .param("captchaToken", "test-token"))
                .andExpect(status().isCreated())
                .andExpect(header().string("X-Verification-Mail", "sent"));
    }

    @Test
    void forgotPassword_whenTheRelayFails_staysSilentInsteadOfFailing() throws Exception {
        cleanTables();
        registerBob();

        org.mockito.Mockito.doThrow(new org.springframework.mail.MailSendException("smtp down"))
                .when(emailSender).send(org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.anyString());

        mockMvc.perform(post("/api/verification/forgot-password")
                        .contentType("application/x-www-form-urlencoded")
                        .param("email", "bob@mail.com"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/verification/reset-password")
                        .contentType("application/x-www-form-urlencoded")
                        .param("username", "bob")
                        .param("code", "123456")
                        .param("newPassword", "newpass456")
                        .param("newPasswordConfirm", "newpass456"))
                .andExpect(status().isBadRequest());
    }
}
