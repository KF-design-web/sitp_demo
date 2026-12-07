package com.example.sitp.auth.captcha.impl;

import com.example.sitp.auth.captcha.RecaptchaService;
import com.example.sitp.auth.captcha.RecaptchaProperties;
import com.example.sitp.auth.exception.InvalidCaptchaException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;

@Service
public class RecaptchaServiceImpl implements RecaptchaService {

    private static final Logger log = LoggerFactory.getLogger(RecaptchaServiceImpl.class);

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(15);

    private final RecaptchaProperties properties;
    private final RestClient restClient;

    @Autowired
    public RecaptchaServiceImpl(RecaptchaProperties properties) {
        this(properties, defaultClient());
    }

    @EventListener(ApplicationReadyEvent.class)
    public void warmUp() {
        if (!properties.isVerify()) {
            return;
        }
        Thread thread = new Thread(() -> {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("secret", properties.getSecretKey());
            form.add("response", "startup-warmup");
            long started = System.nanoTime();
            try {
                restClient.post()
                        .uri(properties.getVerifyUrl())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .body(form)
                        .retrieve()
                        .toBodilessEntity();
                log.info("reCAPTCHA warm-up finished in {} ms",
                        (System.nanoTime() - started) / 1_000_000);
            } catch (Exception ignored) {
                log.info("reCAPTCHA warm-up skipped (Google unreachable); the first login will pay the cost");
            }
        }, "recaptcha-warmup");
        thread.setDaemon(true);
        thread.start();
    }

    private static RestClient defaultClient() {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(READ_TIMEOUT);
        return RestClient.builder().requestFactory(factory).build();
    }

    public RecaptchaServiceImpl(RecaptchaProperties properties, RestClient restClient) {
        this.properties = properties;
        this.restClient = restClient;
        if (properties.isVerify()) {
            requireConfigured(properties.getSecretKey(), "app.recaptcha.secret-key");
            requireConfigured(properties.getSiteKey(), "app.recaptcha.site-key");
        } else {
            log.warn("RECAPTCHA VERIFICATION IS OFF (app.recaptcha.verify=false). "
                    + "Only tests may run this way - never a demo or a deployment.");
        }
    }

    public String siteKey() {
        return properties.getSiteKey();
    }

    public void verify(String token) {
        if (token == null || token.isBlank()) {
            throw new InvalidCaptchaException();
        }
        if (!properties.isVerify()) {
            return;
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("secret", properties.getSecretKey());
        form.add("response", token);

        Map<String, Object> answer;
        try {
            answer = restClient.post()
                    .uri(properties.getVerifyUrl())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {
                    });
        } catch (RestClientException e) {
            log.warn("reCAPTCHA could not be reached: {}", e.getMessage());
            throw new InvalidCaptchaException();
        }

        if (answer == null || !Boolean.TRUE.equals(answer.get("success"))) {
            Object codes = answer == null ? null : answer.get("error-codes");
            log.warn("reCAPTCHA refused the token{}", codes == null ? "" : ": " + codes);
            throw new InvalidCaptchaException();
        }
    }

    private static void requireConfigured(String value, String propertyName) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(propertyName + " is required when app.recaptcha.verify=true "
                    + "(set RECAPTCHA_SITE_KEY / RECAPTCHA_SECRET_KEY, or app.recaptcha.verify=false in tests).");
        }
    }
}
