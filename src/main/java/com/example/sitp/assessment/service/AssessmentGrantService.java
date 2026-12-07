package com.example.sitp.assessment.service;

import com.example.sitp.assessment.dto.AssessmentGrantRequest;
import com.example.sitp.assessment.dto.AssessmentGrantResponse;

public interface AssessmentGrantService {

    AssessmentGrantResponse grantAsTrainer(Long actorId, AssessmentGrantRequest request);
    AssessmentGrantResponse grantAsAdmin(Long actorId, AssessmentGrantRequest request);
}
