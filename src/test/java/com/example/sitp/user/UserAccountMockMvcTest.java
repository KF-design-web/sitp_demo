package com.example.sitp.user;

import com.example.sitp.access.repository.SessionRepository;
import com.example.sitp.auth.captcha.RecaptchaService;
import com.example.sitp.user.model.AccountType;
import com.example.sitp.user.model.Role;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class UserAccountMockMvcTest {

    private static final String FORM = "application/x-www-form-urlencoded";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SessionRepository sessionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private RecaptchaService recaptchaService;

    private String email;
    private String username;

    @BeforeEach
    void setUp() {
        sessionRepository.deleteAll();
        String suffix = Long.toString(System.nanoTime(), 36);
        username = "acct" + suffix;
        email = username + "@mail.com";
    }

    private void seedAna() {
        userRepository.save(User.builder()
                .email(email)
                .username(username)
                .passwordHash(passwordEncoder.encode("password123"))
                .role(Role.TRAINEE)
                .accountType(AccountType.OUTSIDER)
                .firstName("Ana")
                .lastName("Example")
                .enabled(true)
                .build());
    }

    private Cookie loginAndGrabCookie(String password) throws Exception {
        String setCookie = mockMvc.perform(post("/api/auth/login")
                        .contentType(FORM)
                        .param("email", email)
                        .param("password", password)
                        .param("captchaToken", "test-token"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getHeader("Set-Cookie");
        String[] nameAndValue = setCookie.split(";", 2)[0].split("=", 2);
        return new Cookie(nameAndValue[0], nameAndValue[1]);
    }

    private org.springframework.test.web.servlet.ResultActions changePassword(
            Cookie cookie, String current, String next, String confirm) throws Exception {
        return mockMvc.perform(post("/api/users/me/password")
                .cookie(cookie)
                .contentType(FORM)
                .param("currentPassword", current)
                .param("newPassword", next)
                .param("newPasswordConfirm", confirm));
    }

    @Test
    void changePassword_requiresAuthentication_401() throws Exception {
        mockMvc.perform(post("/api/users/me/password")
                        .contentType(FORM)
                        .param("currentPassword", "password123")
                        .param("newPassword", "another123")
                        .param("newPasswordConfirm", "another123"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void changePassword_wrongCurrentPassword_400() throws Exception {
        seedAna();
        Cookie cookie = loginAndGrabCookie("password123");

        changePassword(cookie, "wrong-password", "another123", "another123")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Current password is incorrect."));

        loginAndGrabCookie("password123");
    }

    @Test
    void changePassword_confirmationMismatch_400() throws Exception {
        seedAna();
        Cookie cookie = loginAndGrabCookie("password123");

        changePassword(cookie, "password123", "another123", "different123")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Passwords do not match."));
    }

    @Test
    void changePassword_reusingCurrentPassword_400() throws Exception {
        seedAna();
        Cookie cookie = loginAndGrabCookie("password123");

        changePassword(cookie, "password123", "password123", "password123")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Choose a password different from the current one."));
    }

    @Test
    void changePassword_tooShort_400() throws Exception {
        seedAna();
        Cookie cookie = loginAndGrabCookie("password123");

        changePassword(cookie, "password123", "short", "short")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("newPassword")));
    }

    @Test
    void changePassword_success_signsOutEverywhereAndSwitchesThePassword() throws Exception {
        seedAna();
        Cookie oldCookie = loginAndGrabCookie("password123");

        changePassword(oldCookie, "password123", "another123", "another123")
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/auth/me").cookie(oldCookie))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(FORM)
                        .param("email", email)
                        .param("password", "password123")
                        .param("captchaToken", "test-token"))
                .andExpect(status().isUnauthorized());

        loginAndGrabCookie("another123");
    }

    @Test
    void changePassword_jsonBody_isRefused_415() throws Exception {
        seedAna();
        Cookie cookie = loginAndGrabCookie("password123");

        mockMvc.perform(post("/api/users/me/password")
                        .cookie(cookie)
                        .contentType("application/json")
                        .content("{\"currentPassword\":\"password123\",\"newPassword\":\"another123\",\"newPasswordConfirm\":\"another123\"}"))
                .andExpect(status().isUnsupportedMediaType());
    }
}
