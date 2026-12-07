package com.example.sitp.exam.service;

import com.example.sitp.exam.dto.ExamAttemptResponse;
import com.example.sitp.exam.dto.ExamRequest;
import com.example.sitp.exam.dto.ExamResponse;
import com.example.sitp.exam.dto.ExamResultResponse;
import com.example.sitp.exam.dto.ExamStartResponse;
import com.example.sitp.exam.dto.ExamSubmissionRequest;
import com.example.sitp.exam.dto.ExamSummaryResponse;
import java.util.List;

public interface ExamService {

    ExamResponse forTrainer(Long courseId, Long trainerId);
    ExamResponse save(Long courseId, Long trainerId, ExamRequest request);
    void delete(Long courseId, Long trainerId);
    ExamSummaryResponse forLearner(Long courseId, Long userId);
    ExamStartResponse start(Long courseId, Long userId);
    void autosave(Long attemptId, Long userId, ExamSubmissionRequest request);
    ExamResultResponse submit(Long attemptId, Long userId, ExamSubmissionRequest request);
    List<ExamAttemptResponse> myAttempts(Long courseId, Long userId);
}
