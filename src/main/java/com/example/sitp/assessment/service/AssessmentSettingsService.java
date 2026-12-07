package com.example.sitp.assessment.service;

import com.example.sitp.assessment.dto.AssessmentSettingsRequest;
import com.example.sitp.assessment.dto.AssessmentSettingsResponse;
import com.example.sitp.assessment.model.AssessmentSettings;

public interface AssessmentSettingsService {

    AssessmentSettings current();
    AssessmentSettingsResponse settings();
    AssessmentSettingsResponse save(AssessmentSettingsRequest request, Long actorId);
}
