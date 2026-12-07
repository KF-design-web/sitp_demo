package com.example.sitp.auth.captcha;

public interface RecaptchaService {

    void warmUp();
    String siteKey();
    void verify(String token);
}
