package com.example.sitp.certificate.service.impl;

import com.example.sitp.certificate.service.CertificateService;
import com.example.sitp.activity.model.ActivityAction;
import com.example.sitp.activity.model.ActivityTargetType;
import com.example.sitp.activity.service.ActivityLogger;
import com.example.sitp.assessment.dto.CourseResultResponse;
import com.example.sitp.assessment.service.AssessmentResultService;
import com.example.sitp.certificate.dto.CertificateResponse;
import com.example.sitp.certificate.dto.CertificateSettingsRequest;
import com.example.sitp.certificate.dto.CertificateSettingsResponse;
import com.example.sitp.certificate.dto.IssueCertificateRequest;
import com.example.sitp.certificate.dto.PublicCertificateResponse;
import com.example.sitp.certificate.model.Certificate;
import com.example.sitp.certificate.model.CertificateCounter;
import com.example.sitp.certificate.model.CertificateLogoMode;
import com.example.sitp.certificate.model.CertificateSettings;
import com.example.sitp.certificate.repository.CertificateCounterRepository;
import com.example.sitp.certificate.repository.CertificateRepository;
import com.example.sitp.certificate.repository.CertificateSettingsRepository;
import com.example.sitp.course.exception.CourseNotFoundException;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.notification.model.NotificationType;
import com.example.sitp.notification.service.NotificationPublisher;
import com.example.sitp.progress.repository.EnrollmentRepository;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import com.example.sitp.verification.EmailSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class CertificateServiceImpl implements CertificateService {

    static final String DEFAULT_INSTITUTION = "Servoo Infinity Training Platform";
    static final String DEFAULT_TITLE = "Certificate of Completion";

    private final CertificateRepository certificateRepository;
    private final CertificateSettingsRepository settingsRepository;
    private final CertificateCounterRepository counterRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ActivityLogger activityLogger;
    private final EmailSender emailSender;
    private final AssessmentResultService resultService;
    private final NotificationPublisher notificationPublisher;
    private final String publicUrl;

    public CertificateServiceImpl(CertificateRepository certificateRepository,
                              CertificateSettingsRepository settingsRepository,
                              CertificateCounterRepository counterRepository,
                              UserRepository userRepository,
                              CourseRepository courseRepository,
                              EnrollmentRepository enrollmentRepository,
                              ActivityLogger activityLogger,
                              EmailSender emailSender,
                              AssessmentResultService resultService,
                              NotificationPublisher notificationPublisher,
                              @Value("${app.public-url:http://localhost:4200}") String publicUrl) {
        this.certificateRepository = certificateRepository;
        this.settingsRepository = settingsRepository;
        this.counterRepository = counterRepository;
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.activityLogger = activityLogger;
        this.emailSender = emailSender;
        this.resultService = resultService;
        this.notificationPublisher = notificationPublisher;
        this.publicUrl = publicUrl;
    }

    @Transactional(readOnly = true)
    public CertificateSettingsResponse settings() {
        return CertificateSettingsResponse.fromEntity(
                settingsRepository.findById(CertificateSettings.SINGLETON_ID).orElseGet(this::defaults));
    }

    @Transactional
    public CertificateSettingsResponse saveSettings(CertificateSettingsRequest request, Long actorId) {
        String institutionLine = trim(request.getInstitutionLine());
        String certificateTitle = trim(request.getCertificateTitle());
        String signatoryName = trim(request.getSignatoryName());
        String signatoryTitle = trim(request.getSignatoryTitle());

        if (institutionLine.isEmpty() || certificateTitle.isEmpty()
                || signatoryName.isEmpty() || signatoryTitle.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Fill in the institution, the certificate title, the signatory name and the signatory title.");
        }

        CertificateSettings settings = settingsRepository.findById(CertificateSettings.SINGLETON_ID)
                .orElseGet(() -> CertificateSettings.builder().id(CertificateSettings.SINGLETON_ID).build());

        settings.setInstitutionLine(institutionLine);
        settings.setCertificateTitle(certificateTitle);
        settings.setSignatoryName(signatoryName);
        settings.setSignatoryTitle(signatoryTitle);
        settings.setFooterNote(trim(request.getFooterNote()));
        settings.setSignatureUrl(optionalUrl(request.getSignatureUrl(), "signature"));
        settings.setLogoUrl(optionalUrl(request.getLogoUrl(), "logo"));
        settings.setLogoMode(logoMode(request.getLogoMode()));
        settings.setUpdatedAt(LocalDateTime.now());
        settings.setUpdatedByName(actorName(actorId));

        return CertificateSettingsResponse.fromEntity(settingsRepository.save(settings));
    }

    @Transactional(readOnly = true)
    public List<CertificateResponse> list() {
        return certificateRepository.findAllByOrderByIssuedAtDescIdDesc().stream()
                .map(CertificateResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CertificateResponse> myCertificates() {
        return certificateRepository.findAllByHolderIdOrderByIssuedAtDescIdDesc(currentUserId()).stream()
                .map(CertificateResponse::fromEntity)
                .toList();
    }

    @Transactional
    public CertificateResponse issue(IssueCertificateRequest request, Long actorId) {
        String email = trim(request.getEmail()).toLowerCase(Locale.ROOT);
        if (email.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter the learner's email address.");
        }
        if (request.getCourseId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a course.");
        }

        CertificateSettings settings = settingsRepository.findById(CertificateSettings.SINGLETON_ID)
                .orElseGet(this::defaults);
        if (!CertificateSettingsResponse.isReady(settings)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Set the certificate details (institution, title, signatory) before issuing.");
        }

        User holder = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No account with that email."));

        Course course = courseRepository.findById(request.getCourseId())
                .orElseThrow(CourseNotFoundException::new);
        if (course.effectiveStatus() != CourseStatus.APPROVED) {
            throw new CourseNotFoundException();
        }

        if (enrollmentRepository.findByUserIdAndCourseId(holder.getId(), course.getId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This learner has no enrollment for this course.");
        }
        if (certificateRepository.findByHolderIdAndCourseId(holder.getId(), course.getId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This learner already holds a certificate for this course.");
        }

        CourseResultResponse result = resultService.result(holder.getId(), course.getId());
        boolean requestedOverride = Boolean.TRUE.equals(request.getOverride());
        String overrideReason = trim(request.getOverrideReason());
        boolean overrideIssue = requestedOverride && !result.isEligible();
        if (!result.isEligible() && !overrideIssue) {
            String reasons = result.getEligibilityReasons().isEmpty()
                    ? "The certificate requirements are not met."
                    : result.getEligibilityReasons().stream()
                            .map(this::reasonLabel)
                            .collect(Collectors.joining(", "));
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This learner is not eligible yet: " + reasons + ".");
        }
        if (overrideIssue) {
            if (overrideReason.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Give the reason for issuing below the certificate threshold.");
            }
            if (overrideReason.length() > 1000) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Keep the override reason under 1000 characters.");
            }
        }

        LocalDateTime issuedAt = LocalDateTime.now();
        String courseTitle = trim(request.getCourseTitle());
        if (courseTitle.length() > 300) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The course title on the certificate is too long.");
        }
        Certificate certificate = Certificate.builder()
                .serial(nextSerial(issuedAt.getYear()))
                .holder(holder)
                .course(course)
                .courseTitle(courseTitle.isEmpty() ? course.getTitle() : courseTitle)
                .issuedAt(issuedAt)
                .issuedByName(actorName(actorId))
                .institutionLine(settings.getInstitutionLine())
                .certificateTitle(settings.getCertificateTitle())
                .signatoryName(settings.getSignatoryName())
                .signatoryTitle(settings.getSignatoryTitle())
                .footerNote(settings.getFooterNote())
                .signatureUrl(settings.getSignatureUrl())
                .logoUrl(settings.getLogoUrl())
                .logoMode(settings.effectiveLogoMode())
                .finalGradePercent(result.getFinalGradePercent())
                .examPercent(result.getExamBestPercent())
                .quizAveragePercent(result.getQuizAveragePercent())
                .requirementPercent(result.getCertificateThresholdPercent())
                .issuedByOverride(overrideIssue)
                .overrideReason(overrideIssue ? overrideReason : null)
                .build();

        Certificate saved = certificateRepository.save(certificate);
        ActivityAction action = overrideIssue
                ? ActivityAction.CERTIFICATE_OVERRIDE_ISSUED
                : ActivityAction.CERTIFICATE_ISSUED;
        activityLogger.recordAs(actorId, action,
                ActivityTargetType.CERTIFICATE, saved.getId(), saved.getSerial(),
                course.getTitle() + " - " + CertificateResponse.fromEntity(saved).getHolderName()
                        + (overrideIssue ? " (override: " + overrideReason + ")" : ""));
        if (overrideIssue) {
            Integer grade = result.getFinalGradePercent() == null
                    ? null
                    : (int) Math.round(result.getFinalGradePercent());
            notificationPublisher.publish(NotificationType.CERTIFICATE_OVERRIDE_ISSUED,
                    holder.getId(), course.getId(), null, null, null, grade);
        }
        return CertificateResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public PublicCertificateResponse bySerial(String serial) {
        Certificate certificate = certificateRepository.findBySerial(serial)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Certificate not found."));
        return PublicCertificateResponse.fromEntity(certificate);
    }

    @Transactional
    public void email(Long certificateId, String format, Long actorId) {
        if (!"LINK".equalsIgnoreCase(trim(format))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only the secure-link email is available.");
        }
        Certificate certificate = certificateRepository.findById(certificateId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Certificate not found."));
        String holderName = CertificateResponse.displayName(
                certificate.getHolder().getFirstName(),
                certificate.getHolder().getLastName(),
                certificate.getHolder().getUsername());
        String verifyUrl = trimTrailingSlash(publicUrl) + "/verify/" + certificate.getSerial();
        String subject = "Your SITP certificate — " + certificate.printedCourseTitle();
        String body = "Hello " + holderName + ",\n\n"
                + "Your certificate for \"" + certificate.printedCourseTitle() + "\" is ready.\n\n"
                + "Open it here: " + verifyUrl + "\n\n"
                + "Use your browser's Print / Save as PDF to keep a copy.\n\n"
                + "Serial: " + certificate.getSerial() + "\n\n"
                + "SITP";
        try {
            emailSender.send(certificate.getHolder().getEmail(), subject, body);
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The certificate email could not be sent. Try again later.");
        }
        activityLogger.recordAs(actorId, ActivityAction.CERTIFICATE_EMAILED,
                ActivityTargetType.CERTIFICATE, certificate.getId(), certificate.getSerial(),
                "Emailed to " + certificate.getHolder().getEmail());
    }

    private Long currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Long userId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        return userId;
    }

    private String nextSerial(int year) {
        CertificateCounter counter = counterRepository.lockByYear(year)
                .orElseGet(() -> counterRepository.save(CertificateCounter.builder()
                        .year(year)
                        .lastValue(0)
                        .build()));
        counter.setLastValue(counter.getLastValue() + 1);
        counterRepository.save(counter);
        return "SITP-" + year + "-" + String.format("%06d", counter.getLastValue());
    }

    private CertificateSettings defaults() {
        return CertificateSettings.builder()
                .id(CertificateSettings.SINGLETON_ID)
                .institutionLine(DEFAULT_INSTITUTION)
                .certificateTitle(DEFAULT_TITLE)
                .signatoryName("")
                .signatoryTitle("")
                .logoMode(CertificateLogoMode.BOTH)
                .build();
    }

    private String actorName(Long actorId) {
        if (actorId == null) {
            return null;
        }
        return userRepository.findById(actorId)
                .map(user -> CertificateResponse.displayName(
                        user.getFirstName(), user.getLastName(), user.getUsername()))
                .orElse(null);
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private String reasonLabel(String reason) {
        return switch (reason) {
            case "CHAPTERS_INCOMPLETE" -> "chapters are not complete";
            case "FINAL_EXAM_NOT_TAKEN" -> "the final exam has not been taken";
            case "EXAM_NOT_PASSED" -> "the final exam was not passed";
            case "GRADE_BELOW_THRESHOLD" -> "the final grade is below the certificate threshold";
            case "NO_FINAL_GRADE" -> "there is no final grade yet";
            case "NO_ASSESSMENTS" -> "there are no assessments to grade";
            default -> reason.toLowerCase(Locale.ROOT).replace('_', ' ');
        };
    }

    private String optionalUrl(String value, String label) {
        String url = trim(value);
        if (url.isEmpty()) {
            return null;
        }
        if (url.length() > 500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The " + label + " link is too long.");
        }
        return url;
    }

    private CertificateLogoMode logoMode(String value) {
        String mode = trim(value).toUpperCase(Locale.ROOT);
        if (mode.isEmpty()) {
            return CertificateLogoMode.BOTH;
        }
        try {
            return CertificateLogoMode.valueOf(mode);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Choose a valid logo placement.");
        }
    }

    private String trimTrailingSlash(String value) {
        String url = trim(value);
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        return url;
    }
}
