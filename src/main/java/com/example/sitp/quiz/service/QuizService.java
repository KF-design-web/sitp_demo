package com.example.sitp.quiz.service;

import com.example.sitp.quiz.dto.QuizAttemptResponse;
import com.example.sitp.quiz.dto.QuizRequest;
import com.example.sitp.quiz.dto.QuizResponse;
import com.example.sitp.quiz.dto.QuizResultResponse;
import com.example.sitp.quiz.dto.QuizSubmissionRequest;
import java.util.List;

public interface QuizService {

    QuizResponse forTrainer(Long chapterId, Long trainerId);
    QuizResponse forLearner(Long chapterId, Long userId);
    QuizResponse save(Long chapterId, Long trainerId, QuizRequest request);
    void delete(Long chapterId, Long trainerId);
    QuizResultResponse submit(Long chapterId, Long userId, QuizSubmissionRequest request);
    List<QuizAttemptResponse> myAttempts(Long chapterId, Long userId);
}
