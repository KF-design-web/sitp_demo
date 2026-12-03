package com.example.sitp.progress.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class CourseProgressResponse {

    private final Long courseId;

    private final int percent;

    private final int completedChapters;

    private final int totalChapters;

    private final Long resumeChapterId;

    private final List<ChapterProgressResponse> chapters;
}
