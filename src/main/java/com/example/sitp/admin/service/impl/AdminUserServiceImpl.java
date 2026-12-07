package com.example.sitp.admin.service.impl;

import com.example.sitp.admin.service.AdminUserService;
import com.example.sitp.access.repository.RedeemableCodeRepository;
import com.example.sitp.access.repository.SessionRepository;
import com.example.sitp.activity.model.ActivityAction;
import com.example.sitp.activity.model.ActivityTargetType;
import com.example.sitp.activity.service.ActivityLogger;
import com.example.sitp.admin.dto.AdminCreateUserRequest;
import com.example.sitp.admin.dto.AdminUserResponse;
import com.example.sitp.admin.exception.UserHasHistoryException;
import com.example.sitp.auth.exception.EmailAlreadyExistsException;
import com.example.sitp.auth.exception.UsernameAlreadyExistsException;
import com.example.sitp.certificate.repository.CertificateRepository;
import com.example.sitp.course.repository.ChapterNoteRepository;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.course.repository.CourseReviewLogRepository;
import com.example.sitp.payment.repository.PaymentProofRepository;
import com.example.sitp.rating.repository.CourseRatingRepository;
import com.example.sitp.user.model.Role;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import com.example.sitp.verification.VerificationCodeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
public class AdminUserServiceImpl implements AdminUserService {

    private final UserRepository userRepository;
    private final SessionRepository sessionRepository;
    private final VerificationCodeRepository verificationCodeRepository;
    private final CourseRepository courseRepository;
    private final PaymentProofRepository paymentProofRepository;
    private final RedeemableCodeRepository codeRepository;
    private final ChapterNoteRepository noteRepository;
    private final CourseReviewLogRepository reviewLogRepository;
    private final CertificateRepository certificateRepository;
    private final CourseRatingRepository ratingRepository;
    private final PasswordEncoder passwordEncoder;
    private final ActivityLogger activityLogger;

    public AdminUserServiceImpl(UserRepository userRepository,
                            SessionRepository sessionRepository,
                            VerificationCodeRepository verificationCodeRepository,
                            CourseRepository courseRepository,
                            PaymentProofRepository paymentProofRepository,
                            RedeemableCodeRepository codeRepository,
                            ChapterNoteRepository noteRepository,
                            CourseReviewLogRepository reviewLogRepository,
                            CertificateRepository certificateRepository,
                            CourseRatingRepository ratingRepository,
                            PasswordEncoder passwordEncoder,
                            ActivityLogger activityLogger) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.verificationCodeRepository = verificationCodeRepository;
        this.courseRepository = courseRepository;
        this.paymentProofRepository = paymentProofRepository;
        this.codeRepository = codeRepository;
        this.noteRepository = noteRepository;
        this.reviewLogRepository = reviewLogRepository;
        this.certificateRepository = certificateRepository;
        this.ratingRepository = ratingRepository;
        this.passwordEncoder = passwordEncoder;
        this.activityLogger = activityLogger;
    }

    @Transactional
    public AdminUserResponse create(AdminCreateUserRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        String username = request.getUsername().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException();
        }
        if (userRepository.existsByUsername(username)) {
            throw new UsernameAlreadyExistsException();
        }

        User user = User.builder()
                .email(email)
                .username(username)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .role(request.getRole())
                .accountType(request.getAccountType())
                .enabled(request.getEnabled() == null || request.getEnabled())
                .build();

        User saved = userRepository.save(user);
        activityLogger.record(ActivityAction.USER_CREATED, ActivityTargetType.USER,
                saved.getId(), saved.getUsername(),
                saved.getRole().name() + " · " + saved.getAccountType().name());
        return AdminUserResponse.fromEntity(saved);
    }

    @Transactional
    public AdminUserResponse setEnabled(Long userId, boolean enabled) {
        User user = requireUser(userId);
        Long actorId = activityLogger.currentUserId();

        if (!enabled && actorId != null && actorId.equals(userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You cannot disable your own account.");
        }
        if (!enabled && user.getRole() == Role.BOSS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Boss accounts cannot be disabled.");
        }

        user.setEnabled(enabled);
        User saved = userRepository.save(user);
        if (!enabled) {
            sessionRepository.invalidateByUserId(userId);
        }

        activityLogger.record(enabled ? ActivityAction.USER_ENABLED : ActivityAction.USER_DISABLED,
                ActivityTargetType.USER, saved.getId(), saved.getUsername(),
                saved.getRole().name() + " · " + saved.getAccountType().name());
        return AdminUserResponse.fromEntity(saved);
    }

    @Transactional
    public void delete(Long userId) {
        User user = requireUser(userId);
        Long actorId = activityLogger.currentUserId();

        if (actorId != null && actorId.equals(userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You cannot delete your own account.");
        }
        if (user.getRole() == Role.BOSS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Boss accounts cannot be deleted.");
        }
        if (hasHistory(userId)) {
            throw new UserHasHistoryException();
        }

        sessionRepository.deleteByUserId(userId);
        verificationCodeRepository.deleteByUsernameIgnoreCase(user.getUsername());
        userRepository.delete(user);
        activityLogger.record(ActivityAction.USER_DELETED, ActivityTargetType.USER,
                userId, user.getUsername(),
                user.getRole().name() + " · " + user.getAccountType().name());
    }

    private User requireUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
    }

    private boolean hasHistory(Long userId) {
        return courseRepository.countByTrainerId(userId) > 0
                || paymentProofRepository.countByUploaderId(userId) > 0
                || paymentProofRepository.countByDecidedById(userId) > 0
                || codeRepository.countByClaimantId(userId) > 0
                || codeRepository.countByRevokedById(userId) > 0
                || noteRepository.countByUserId(userId) > 0
                || reviewLogRepository.countByReviewerId(userId) > 0
                || certificateRepository.countByHolderId(userId) > 0
                || ratingRepository.countByUserId(userId) > 0;
    }
}
