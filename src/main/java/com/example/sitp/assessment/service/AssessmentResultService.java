package com.example.sitp.assessment.service;

import com.example.sitp.assessment.dto.CourseResultResponse;
import com.example.sitp.assessment.dto.CourseResultsResponse;
import com.example.sitp.assessment.dto.LearnerResultsResponse;

public interface AssessmentResultService {

    CourseResultResponse result(Long learnerId, Long courseId);
    LearnerResultsResponse learnerResults(Long learnerId);
    CourseResultsResponse courseResults(Long courseId);
}
