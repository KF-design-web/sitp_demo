package com.example.sitp.verification;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MailConfigurationCheckTest {

    private static MailConfigurationCheck check(boolean enabled, String username, String password, String from) {
        return new MailConfigurationCheck(enabled, "smtp.gmail.com", 587, username, password, from);
    }

    @Test
    void disabledMail_neverBlocksStartup() {
        assertThatCode(() -> check(false, "", "", "").check()).doesNotThrowAnyException();
    }

    @Test
    void enabledWithoutPassword_stopsStartupAndSaysWhy() {
        assertThatThrownBy(() -> check(true, "me@gmail.com", "  ", "me@gmail.com").check())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SPRING_MAIL_PASSWORD is empty")
                .hasMessageContaining("MAIL_ENABLED=false");
    }

    @Test
    void enabledWithoutUsername_stopsStartupAndSaysWhy() {
        assertThatThrownBy(() -> check(true, "", "app password here", "me@gmail.com").check())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SPRING_MAIL_USERNAME is empty");
    }

    @Test
    void enabledAndFullyConfigured_startsCleanly() {
        assertThatCode(() -> check(true, "me@gmail.com", "abcdefghijklmnop", "SITP <me@gmail.com>").check())
                .doesNotThrowAnyException();
    }
}
