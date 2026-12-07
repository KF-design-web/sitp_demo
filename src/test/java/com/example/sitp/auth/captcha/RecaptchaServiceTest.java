package com.example.sitp.auth.captcha;

import com.example.sitp.auth.captcha.impl.RecaptchaServiceImpl;
import com.example.sitp.auth.exception.InvalidCaptchaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.http.HttpMethod.POST;

class RecaptchaServiceTest {

    private static final String VERIFY_URL = "https://recaptcha.test/siteverify";

    private RecaptchaProperties properties;
    private RestClient.Builder builder;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        properties = new RecaptchaProperties();
        properties.setVerify(true);
        properties.setSiteKey("test-site-key");
        properties.setSecretKey("test-secret-key");
        properties.setVerifyUrl(VERIFY_URL);

        builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
    }

    private RecaptchaService service() {
        return new RecaptchaServiceImpl(properties, builder.build());
    }

    @Test
    void blankToken_isRefusedWithoutCallingGoogle() {
        assertThrows(InvalidCaptchaException.class, () -> service().verify("  "));
        server.verify();
    }

    @Test
    void googleSuccess_letsTheAttemptThrough() {
        server.expect(requestTo(VERIFY_URL))
                .andExpect(method(POST))
                .andExpect(content().string(containsString("response=the-token")))
                .andExpect(content().string(containsString("secret=test-secret-key")))
                .andRespond(withSuccess("{\"success\": true}", MediaType.APPLICATION_JSON));

        assertDoesNotThrow(() -> service().verify("the-token"));
        server.verify();
    }

    @Test
    void googleRefusal_throws() {
        server.expect(requestTo(VERIFY_URL))
                .andRespond(withSuccess(
                        "{\"success\": false, \"error-codes\": [\"invalid-input-response\"]}",
                        MediaType.APPLICATION_JSON));

        assertThrows(InvalidCaptchaException.class, () -> service().verify("stale-token"));
        server.verify();
    }

    @Test
    void googleUnreachable_throws_insteadOfPassing() {
        server.expect(requestTo(VERIFY_URL))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThrows(InvalidCaptchaException.class, () -> service().verify("any-token"));
        server.verify();
    }

    @Test
    void verifyOff_skipsGoogle_butStillNeedsAToken() {
        properties.setVerify(false);
        RecaptchaService service = service();

        assertDoesNotThrow(() -> service.verify("anything"));
        assertThrows(InvalidCaptchaException.class, () -> service.verify(""));
        server.verify();
    }

    @Test
    void verifyOn_withoutKeys_failsTheBoot() {
        properties.setSecretKey(" ");
        assertThrows(IllegalStateException.class, this::service);

        properties.setSecretKey("test-secret-key");
        properties.setSiteKey(null);
        assertThrows(IllegalStateException.class, this::service);
    }
}
