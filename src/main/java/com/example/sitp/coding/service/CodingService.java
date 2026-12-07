package com.example.sitp.coding.service;

import com.example.sitp.coding.dto.CodingDraftRequest;
import com.example.sitp.coding.dto.CodingDraftResponse;
import com.example.sitp.coding.dto.CodingExerciseRequest;
import com.example.sitp.coding.dto.CodingExerciseResponse;

public interface CodingService {

    CodingExerciseResponse trainerForChapter(Long chapterId, Long trainerId);
    CodingExerciseResponse trainerForQuiz(Long chapterId, Long trainerId);
    CodingExerciseResponse saveForChapter(Long chapterId, Long trainerId, CodingExerciseRequest request);
    CodingExerciseResponse saveForQuiz(Long chapterId, Long trainerId, CodingExerciseRequest request);
    void deleteForChapter(Long chapterId, Long trainerId);
    void deleteForQuiz(Long chapterId, Long trainerId);
    CodingExerciseResponse learnerForChapter(Long chapterId, Long userId);
    CodingExerciseResponse learnerForQuiz(Long chapterId, Long userId);
    CodingDraftResponse draft(Long exerciseId, Long userId);
    CodingDraftResponse saveDraft(Long exerciseId, Long userId, CodingDraftRequest request);
}
