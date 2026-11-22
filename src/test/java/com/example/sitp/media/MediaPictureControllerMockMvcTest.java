package com.example.sitp.media;

import com.example.sitp.access.repository.SessionRepository;
import com.example.sitp.common.PictureStorageService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class MediaPictureControllerMockMvcTest {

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
    private PictureStorageService pictureStorageService;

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

    private MockMultipartFile png() {
        return new MockMultipartFile(
                "file", "avatar.png", "image/png", "fake-png-bytes".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void anonymousUpload_earnsTheBuildingsLock_401() throws Exception {
        cleanTables();

        mockMvc.perform(multipart("/api/media/pictures").file(png()))
                .andExpect(status().isUnauthorized());

        verify(pictureStorageService, never()).store(any());
    }

    @Test
    void memberUpload_201_withTheStoredUrl() throws Exception {
        cleanTables();
        seedMember();
        jakarta.servlet.http.Cookie cookie = loginAndGrabCookie("member@mail.com");
        when(pictureStorageService.store(any()))
                .thenReturn("https://cdn.example.com/pictures/abc.png");

        mockMvc.perform(multipart("/api/media/pictures").file(png()).cookie(cookie))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.url").value("https://cdn.example.com/pictures/abc.png"));

        verify(pictureStorageService).store(any());
    }

    @Test
    void memberUpload_missingFile_400_andStorageIsNeverAsked() throws Exception {
        cleanTables();
        seedMember();
        jakarta.servlet.http.Cookie cookie = loginAndGrabCookie("member@mail.com");

        mockMvc.perform(multipart("/api/media/pictures").cookie(cookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("JPG, PNG, WebP or GIF")));

        verify(pictureStorageService, never()).store(any());
    }

    @Test
    void memberUpload_nonImage_400_andStorageIsNeverAsked() throws Exception {
        cleanTables();
        seedMember();
        jakarta.servlet.http.Cookie cookie = loginAndGrabCookie("member@mail.com");
        MockMultipartFile note = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/media/pictures").file(note).cookie(cookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message", containsString("JPG, PNG, WebP or GIF")));

        verify(pictureStorageService, never()).store(any());
    }

    @Test
    void memberUpload_oversizeImage_400_andStorageIsNeverAsked() throws Exception {
        cleanTables();
        seedMember();
        jakarta.servlet.http.Cookie cookie = loginAndGrabCookie("member@mail.com");
        MockMultipartFile huge = new MockMultipartFile(
                "file", "huge.png", "image/png", new byte[5 * 1024 * 1024 + 1]);

        mockMvc.perform(multipart("/api/media/pictures").file(huge).cookie(cookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("5 MB")));

        verify(pictureStorageService, never()).store(any());
    }
}
