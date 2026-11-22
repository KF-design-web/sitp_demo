package com.example.sitp.media;

import com.example.sitp.access.repository.SessionRepository;
import com.example.sitp.common.VideoStorageService;
import com.example.sitp.user.model.AccountType;
import com.example.sitp.user.model.Role;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class MediaVideoControllerMockMvcTest {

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
    private VideoStorageService videoStorageService;

    private void cleanTables() {
        sessionRepository.deleteAll();
        userRepository.deleteAll();
    }

    private User seedMember() {
        return userRepository.save(User.builder()
                .email("member@mail.com")
                .username("member")
                .passwordHash(passwordEncoder.encode("password123"))
                .role(Role.TRAINEE)
                .accountType(AccountType.OUTSIDER)
                .firstName("Test")
                .lastName("Member")
                .enabled(true)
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

    private MockMultipartFile mp4() {
        return new MockMultipartFile(
                "file", "episode.mp4", "video/mp4", "fake-mp4-bytes".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void anonymousUpload_earnsTheBuildingsLock_401() throws Exception {
        cleanTables();

        mockMvc.perform(multipart("/api/media/videos").file(mp4()))
                .andExpect(status().isUnauthorized());

        verify(videoStorageService, never()).store(any());
    }

    @Test
    void memberUpload_201_withTheStoredUrl() throws Exception {
        cleanTables();
        seedMember();
        jakarta.servlet.http.Cookie cookie = loginAndGrabCookie("member@mail.com");
        when(videoStorageService.store(any()))
                .thenReturn("/api/media/videos/videos/abc.mp4");

        mockMvc.perform(multipart("/api/media/videos").file(mp4()).cookie(cookie))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.url").value("/api/media/videos/videos/abc.mp4"));

        verify(videoStorageService).store(any());
    }

    @Test
    void memberUpload_nonVideo_400_andStorageIsNeverAsked() throws Exception {
        cleanTables();
        seedMember();
        jakarta.servlet.http.Cookie cookie = loginAndGrabCookie("member@mail.com");
        MockMultipartFile note = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/media/videos").file(note).cookie(cookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("MP4, WebM, OGG or MOV")));

        verify(videoStorageService, never()).store(any());
    }
}
