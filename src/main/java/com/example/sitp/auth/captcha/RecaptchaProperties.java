package com.example.sitp.auth.captcha;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.recaptcha")
public class RecaptchaProperties {

    private boolean verify = true;

    private String siteKey;
    private String secretKey;
    private String verifyUrl = "https://www.google.com/recaptcha/api/siteverify";
}
