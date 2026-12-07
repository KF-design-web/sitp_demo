package com.example.sitp.assessment.service.impl;

import com.example.sitp.assessment.service.AssessmentSettingsService;
import com.example.sitp.assessment.dto.AssessmentSettingsRequest;
import com.example.sitp.assessment.dto.AssessmentSettingsResponse;
import com.example.sitp.assessment.model.AssessmentSettings;
import com.example.sitp.assessment.repository.AssessmentSettingsRepository;
import com.example.sitp.activity.model.ActivityAction;
import com.example.sitp.activity.model.ActivityTargetType;
import com.example.sitp.activity.service.ActivityLogger;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class AssessmentSettingsServiceImpl implements AssessmentSettingsService {

    private final AssessmentSettingsRepository settingsRepository;
    private final UserRepository userRepository;
    private final ActivityLogger activityLogger;

    public AssessmentSettingsServiceImpl(AssessmentSettingsRepository settingsRepository,
                                     UserRepository userRepository,
                                     ActivityLogger activityLogger) {
        this.settingsRepository = settingsRepository;
        this.userRepository = userRepository;
        this.activityLogger = activityLogger;
    }

    @Transactional(readOnly = true)
    public AssessmentSettings current() {
        return settingsRepository.findById(AssessmentSettings.SINGLETON_ID)
                .orElseGet(AssessmentSettings::defaults);
    }

    @Transactional(readOnly = true)
    public AssessmentSettingsResponse settings() {
        return AssessmentSettingsResponse.fromEntity(current());
    }

    @Transactional
    public AssessmentSettingsResponse save(AssessmentSettingsRequest request, Long actorId) {
        AssessmentSettings current = current();
        int quizWeight = value(request == null ? null : request.getQuizWeightPercent(),
                current.getQuizWeightPercent());
        int examWeight = value(request == null ? null : request.getExamWeightPercent(),
                current.getExamWeightPercent());
        if (quizWeight < 0 || quizWeight > 100 || examWeight < 0 || examWeight > 100) {
            throw bad("The quiz and exam weights must each be between 0 and 100.");
        }
        if (quizWeight + examWeight != 100) {
            throw bad("The quiz and exam weights must add up to 100.");
        }

        int passGrade = percent(request == null ? null : request.getPassGradePercent(),
                current.getPassGradePercent(), "The pass grade");
        int examPass = percent(request == null ? null : request.getExamPassPercent(),
                current.getExamPassPercent(), "The exam pass mark");
        int threshold = percent(request == null ? null : request.getCertificateThresholdPercent(),
                current.getCertificateThresholdPercent(), "The certificate threshold");

        int questionCount = value(request == null ? null : request.getExamQuestionCount(),
                current.getExamQuestionCount());
        if (questionCount < 1 || questionCount > 200) {
            throw bad("The exam must draw between 1 and 200 questions.");
        }
        int maxAttempts = value(request == null ? null : request.getExamMaxAttempts(),
                current.getExamMaxAttempts());
        if (maxAttempts < 1 || maxAttempts > 10) {
            throw bad("The exam must allow between 1 and 10 attempts.");
        }
        int cooldownDays = value(request == null ? null : request.getExamCooldownDays(),
                current.getExamCooldownDays());
        if (cooldownDays < 0 || cooldownDays > 365) {
            throw bad("The cool-down must be between 0 and 365 days.");
        }
        int minutes = value(request == null ? null : request.getExamTimeLimitMinutes(),
                current.getExamTimeLimitMinutes());
        if (minutes < 1 || minutes > 600) {
            throw bad("The exam time limit must be between 1 and 600 minutes.");
        }

        AssessmentSettings settings = AssessmentSettings.builder()
                .id(AssessmentSettings.SINGLETON_ID)
                .quizWeightPercent(quizWeight)
                .examWeightPercent(examWeight)
                .passGradePercent(passGrade)
                .examPassPercent(examPass)
                .examQuestionCount(questionCount)
                .examMaxAttempts(maxAttempts)
                .examCooldownDays(cooldownDays)
                .examTimeLimitMinutes(minutes)
                .certificateThresholdPercent(threshold)
                .updatedAt(LocalDateTime.now())
                .updatedByName(actorName(actorId))
                .build();
        AssessmentSettings saved = settingsRepository.save(settings);

        activityLogger.recordAs(actorId, ActivityAction.ASSESSMENT_SETTINGS_UPDATED,
                ActivityTargetType.ASSESSMENT, null, "Assessment settings",
                "Quiz " + quizWeight + "% / exam " + examWeight + "% / grade " + passGrade
                        + "% / certificate " + threshold + "%");
        return AssessmentSettingsResponse.fromEntity(saved);
    }

    private int value(Integer candidate, int fallback) {
        return candidate == null ? fallback : candidate;
    }

    private int percent(Integer candidate, int fallback, String label) {
        int value = value(candidate, fallback);
        if (value < 1 || value > 100) {
            throw bad(label + " must be between 1 and 100.");
        }
        return value;
    }

    private String actorName(Long actorId) {
        if (actorId == null) {
            return null;
        }
        User actor = userRepository.findById(actorId).orElse(null);
        if (actor == null) {
            return null;
        }
        String name = ((actor.getFirstName() == null ? "" : actor.getFirstName()) + " "
                + (actor.getLastName() == null ? "" : actor.getLastName())).trim();
        return name.isEmpty() ? actor.getUsername() : name;
    }

    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
