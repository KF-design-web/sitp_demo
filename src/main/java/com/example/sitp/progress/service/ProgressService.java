package com.example.sitp.progress.service;

import com.example.sitp.progress.dto.ChapterProgressResponse;
import com.example.sitp.progress.dto.CourseProgressResponse;
import com.example.sitp.progress.dto.ProgressUpdateRequest;

public interface ProgressService {

    ChapterProgressResponse save(Long userId, Long chapterId, ProgressUpdateRequest request);
    CourseProgressResponse courseProgress(Long userId, Long courseId);
}
