package com.example.sitp.verification.impl;

import com.example.sitp.verification.VerificationService;
import com.example.sitp.verification.EmailSender;
import com.example.sitp.verification.SessionRepositoryPort;
import com.example.sitp.verification.VerificationCode;
import com.example.sitp.verification.VerificationCodeRepository;
import com.example.sitp.verification.VerificationPurpose;
import com.example.sitp.activity.model.ActivityAction;
import com.example.sitp.activity.model.ActivityTargetType;
import com.example.sitp.activity.service.ActivityLogger;
import com.example.sitp.auth.exception.PasswordMismatchException;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import com.example.sitp.verification.exception.NoPendingVerificationException;
import com.example.sitp.verification.exception.ResendTooSoonException;
import com.example.sitp.verification.exception.VerificationCodeInvalidException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class VerificationServiceImpl implements VerificationService {

    static final Duration CODE_LIFETIME = Duration.ofMinutes(15);

    static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);

    private static final Logger log = LoggerFactory.getLogger(VerificationServiceImpl.class);

    private static final SecureRandom RANDOM = new SecureRandom();

    private final VerificationCodeRepository codeRepository;
    private final UserRepository userRepository;
    private final SessionRepositoryPort sessionPort;
    private final EmailSender emailSender;
    private final PasswordEncoder passwordEncoder;
    private final ActivityLogger activityLogger;
    private final String fromLabel;

    public VerificationServiceImpl(VerificationCodeRepository codeRepository,
                               UserRepository userRepository,
                               SessionRepositoryPort sessionPort,
                               EmailSender emailSender,
                               PasswordEncoder passwordEncoder,
                               ActivityLogger activityLogger,
                               @Value("${app.mail.from}") String fromLabel) {
        this.codeRepository = codeRepository;
        this.userRepository = userRepository;
        this.sessionPort = sessionPort;
        this.emailSender = emailSender;
        this.passwordEncoder = passwordEncoder;
        this.activityLogger = activityLogger;
        this.fromLabel = fromLabel;
    }

    @Transactional
    public boolean issueEmailVerification(User user) {
        IssuedCode issued = issue(user.getUsername(), VerificationPurpose.VERIFY_EMAIL);
        try {
            emailSender.send(user.getEmail(),
                    "Your SITP verification code",
                    "Hello " + user.getFirstName() + ",\n\n"
                            + "Your SITP verification code is: " + issued.plaintext() + "\n"
                            + "It expires in 15 minutes.\n\n"
                            + fromLabel);
            return true;
        } catch (MailException e) {
            issued.row().setUsed(true);
            codeRepository.save(issued.row());
            log.error("Verification email to {} could not be delivered ({}). "
                            + "The account is kept and the code was retired; "
                            + "the user can request another code via /api/verification/resend-verification.",
                    user.getEmail(), e.getMessage());
            return false;
        }
    }

    @Transactional
    public void resendEmailVerification(String username) {
        User user = userRepository.findByUsername(username.trim().toLowerCase(Locale.ROOT))
                .filter(candidate -> !candidate.isEnabled())
                .orElseThrow(NoPendingVerificationException::new);

        boolean justSent = codeRepository
                .findFirstByUsernameIgnoreCaseAndPurposeAndUsedFalseOrderByCreatedAtDesc(
                        user.getUsername(), VerificationPurpose.VERIFY_EMAIL)
                .map(VerificationCode::getCreatedAt)
                .filter(sentAt -> sentAt.isAfter(LocalDateTime.now().minus(RESEND_COOLDOWN)))
                .isPresent();
        if (justSent) {
            throw new ResendTooSoonException();
        }

        if (!issueEmailVerification(user)) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The verification email could not be sent. Please try again in a moment.");
        }
    }

    @Transactional
    public User verifyEmail(String username, String code) {
        VerificationCode row = consume(username, VerificationPurpose.VERIFY_EMAIL, code);

        User user = userRepository.findByUsername(username)
                .orElseThrow(VerificationCodeInvalidException::new);

        user.setEnabled(true);
        userRepository.save(user);
        row.setUsed(true);
        codeRepository.save(row);
        activityLogger.recordAs(user.getId(), ActivityAction.USER_VERIFIED,
                ActivityTargetType.USER, user.getId(), user.getUsername(), "Email verified");
        return user;
    }

    @Transactional
    public void issuePasswordReset(String email) {
        userRepository.findByEmail(email).ifPresent(user -> {
            IssuedCode issued = issue(user.getUsername(), VerificationPurpose.RESET_PASSWORD);
            try {
                emailSender.send(user.getEmail(),
                        "Your SITP password-reset code",
                        "Hello " + user.getFirstName() + ",\n\n"
                                + "Your SITP password-reset code is: " + issued.plaintext() + "\n"
                                + "It expires in 15 minutes.\n\n"
                                + fromLabel);
            } catch (MailException e) {
                issued.row().setUsed(true);
                codeRepository.save(issued.row());
                log.error("Password-reset email to {} could not be delivered ({}). The code was retired; "
                        + "the caller still gets 204 so the endpoint keeps hiding which accounts exist. "
                        + "Ask for another code with POST /api/verification/forgot-password.",
                        user.getEmail(), e.getMessage());
            }
        });
    }

    @Transactional
    public void resetPassword(String username, String code, String newPassword, String newPasswordConfirm) {
        if (!newPassword.equals(newPasswordConfirm)) {
            throw new PasswordMismatchException();
        }

        VerificationCode row = consume(username, VerificationPurpose.RESET_PASSWORD, code);

        User user = userRepository.findByUsername(username)
                .orElseThrow(VerificationCodeInvalidException::new);

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.saveAndFlush(user);
        row.setUsed(true);
        codeRepository.save(row);
        activityLogger.recordAs(user.getId(), ActivityAction.USER_PASSWORD_RESET,
                ActivityTargetType.USER, user.getId(), user.getUsername(), "Password reset");

        sessionPort.invalidateByUserId(user.getId());
    }

    private record IssuedCode(String plaintext, VerificationCode row) {
    }

    private IssuedCode issue(String username, VerificationPurpose purpose) {
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        VerificationCode row = codeRepository.save(VerificationCode.builder()
                .username(username.toLowerCase())
                .purpose(purpose)
                .codeHash(passwordEncoder.encode(code))
                .expiresAt(LocalDateTime.now().plus(CODE_LIFETIME))
                .build());
        return new IssuedCode(code, row);
    }

    private VerificationCode consume(String username, VerificationPurpose purpose, String code) {
        VerificationCode row = codeRepository
                .findFirstByUsernameIgnoreCaseAndPurposeAndUsedFalseOrderByCreatedAtDesc(username, purpose)
                .filter(r -> r.getExpiresAt().isAfter(LocalDateTime.now()))
                .orElseThrow(VerificationCodeInvalidException::new);

        if (!passwordEncoder.matches(code, row.getCodeHash())) {
            throw new VerificationCodeInvalidException();
        }
        return row;
    }
}
