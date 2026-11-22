package com.example.sitp.verification;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class MailConfigurationCheck {

    private static final Logger log = LoggerFactory.getLogger(MailConfigurationCheck.class);

    private final boolean enabled;
    private final String host;
    private final int port;
    private final String username;
    private final String password;
    private final String from;

    public MailConfigurationCheck(@Value("${app.mail.enabled:false}") boolean enabled,
                                  @Value("${spring.mail.host:}") String host,
                                  @Value("${spring.mail.port:587}") int port,
                                  @Value("${spring.mail.username:}") String username,
                                  @Value("${spring.mail.password:}") String password,
                                  @Value("${app.mail.from:}") String from) {
        this.enabled = enabled;
        this.host = host;
        this.port = port;
        this.username = username;
        this.password = password;
        this.from = from;
    }

    @PostConstruct
    void check() {
        if (!enabled) {
            log.warn("MAIL IS OFF (app.mail.enabled=false): verification and reset codes are printed to this console "
                    + "only and never emailed. Set MAIL_ENABLED=true plus SPRING_MAIL_USERNAME, "
                    + "SPRING_MAIL_PASSWORD (a Google App Password) and MAIL_FROM in the project .env, then restart.");
            return;
        }

        List<String> problems = new ArrayList<>();
        if (!StringUtils.hasText(username)) {
            problems.add("SPRING_MAIL_USERNAME is empty");
        }
        if (!StringUtils.hasText(password)) {
            problems.add("SPRING_MAIL_PASSWORD is empty (Gmail needs a 16-character App Password, "
                    + "not the account password)");
        }
        if (!StringUtils.hasText(from)) {
            problems.add("MAIL_FROM is empty");
        }
        if (!problems.isEmpty()) {
            throw new IllegalStateException("Mail is enabled but not usable: " + String.join("; ", problems)
                    + ". Fill them in .env, or set MAIL_ENABLED=false to fall back to console codes.");
        }

        String fromAddress = addressOf(from);
        if (isGmail() && passwordWithoutSpaces().length() != 16) {
            log.warn("Mail: SPRING_MAIL_PASSWORD is {} characters, but a Google App Password is 16. "
                    + "Gmail will most likely answer 535 — generate one at myaccount.google.com/apppasswords.",
                    passwordWithoutSpaces().length());
        }
        if (!fromAddress.equalsIgnoreCase(username.trim())) {
            log.warn("Mail: MAIL_FROM ({}) is not the authenticated mailbox ({}). Gmail rejects mail "
                    + "sent as an address it does not own; set MAIL_FROM to the same address.",
                    fromAddress, username);
        }

        log.info("MAIL IS ON: delivering through {}:{} as {}, with From: {}", host, port, username, from);
    }

    private boolean isGmail() {
        return host != null && host.toLowerCase(Locale.ROOT).contains("gmail");
    }

    private String passwordWithoutSpaces() {
        return password == null ? "" : password.replace(" ", "");
    }

    private static String addressOf(String value) {
        int open = value.indexOf('<');
        int close = value.indexOf('>', open + 1);
        return open >= 0 && close > open ? value.substring(open + 1, close).trim() : value.trim();
    }
}
