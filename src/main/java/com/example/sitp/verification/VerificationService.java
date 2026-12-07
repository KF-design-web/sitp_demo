package com.example.sitp.verification;

import com.example.sitp.user.model.User;

public interface VerificationService {

    boolean issueEmailVerification(User user);
    void resendEmailVerification(String username);
    User verifyEmail(String username, String code);
    void issuePasswordReset(String email);
    void resetPassword(String username, String code, String newPassword, String newPasswordConfirm);
}
